package com.hyperdroid.virt

/**
 * Real virtualization backends. Availability is decided by
 * [BackendDetector] from actual device probes — never assumed.
 */
enum class BackendType(val id: String, val label: String, val description: String) {
    KVM(
        "kvm",
        "QEMU + KVM (matériel)",
        "Accélération matérielle via /dev/kvm. Sur un appareil grand public non rooté, /dev/kvm n'est pas accessible aux applications : ce backend exige un accès root explicite.",
    ),
    QEMU_TCG(
        "qemu_tcg",
        "QEMU TCG (logiciel)",
        "Émulation logicielle ARM64 → ARM64, sans root et sans privilèges. Lente (le processeur invité est émulé) mais réelle : le noyau invité démarre véritablement.",
    ),
    AVF(
        "avf",
        "Android Virtualization Framework",
        "Service système d'Android 13+. Les API de lancement de VM (Microdroid) ne sont pas exposées aux applications tierces : Hyperdroid ne peut pas créer de VM Microdroid en tant qu'application normale. Ce backend reste détecté et documenté.",
    ),
    NONE(
        "none",
        "Aucun backend",
        "Aucune virtualisation disponible sur cet appareil.",
    ),
}

/** Backend selection stored in preferences. */
sealed class VirtBackendPref {
    data object Auto : VirtBackendPref()
    data class Forced(val backend: BackendType) : VirtBackendPref()
}

/** Lifecycle state of a real virtual machine. */
enum class VmState(val label: String) {
    STOPPED("Arrêtée"),
    STARTING("Démarrage"),
    RUNNING("Active"),
    SUSPENDED("Suspendue (SIGSTOP)"),
    ERROR("Erreur"),
}

/**
 * Configuration of one virtual machine. RAM/vCPUs/disk are user-configurable
 * within safe bounds; the kernel/initrd paths point at a downloaded guest
 * image (real files, verified by SHA-256 at download time).
 */
data class VmConfig(
    val id: String,
    val name: String,
    val imageId: String,
    val ramMb: Int,
    val vcpus: Int,
    val diskMb: Int, // 0 = no virtual disk (kernel + initramfs only)
    val kernelPath: String,
    val initrdPath: String,
    val diskPath: String?,
    val createdAtMs: Long,
) {
    companion object {
        const val MIN_RAM_MB = 256
        const val MAX_RAM_MB = 2048
        const val MIN_VCPUS = 1
        const val MAX_VCPUS = 4

        fun sanitize(ramMb: Int, vcpus: Int): Pair<Int, Int> =
            ramMb.coerceIn(MIN_RAM_MB, MAX_RAM_MB) to vcpus.coerceIn(MIN_VCPUS, MAX_VCPUS)
    }
}

/**
 * Launch options chosen by Multiverse feature flags. Every field maps to a
 * real QEMU argument (or engine behavior) — see QemuArgsBuilder.
 */
data class VirtLaunchOptions(
    val tcgMultiThread: Boolean = false,
    val userNetworking: Boolean = false,
    val vncDisplay: Boolean = false,
    val verboseConsole: Boolean = false,
    val virtioGpu: Boolean = false,
    val biosPath: String? = null,
)

/**
 * Pure QEMU command-line construction. Unit-tested: the exact arguments a
 * real boot uses, with no invented flags.
 *
 * Direct kernel boot on the QEMU `virt` machine needs no guest firmware:
 * the kernel is loaded directly by QEMU. The UART is ttyAMA0.
 *
 * Display: `-nographic` wires the serial console to stdio; when a VNC
 * display is requested we instead use `-display none -serial stdio` so the
 * framebuffer is served on 127.0.0.1:1 (port 5901) for the in-app viewer.
 */
object QemuArgsBuilder {

    fun buildArgs(
        qemuBinPath: String,
        config: VmConfig,
        useKvm: Boolean,
        options: VirtLaunchOptions = VirtLaunchOptions(),
    ): List<String> {
        val args = mutableListOf(
            qemuBinPath,
            "-M", "virt",
            "-cpu", if (useKvm) "host" else "cortex-a57",
            "-smp", config.vcpus.toString(),
            "-m", config.ramMb.toString(),
        )
        if (useKvm) {
            args += "-enable-kvm"
        } else if (options.tcgMultiThread) {
            args += listOf("-accel", "tcg,thread=multi")
        }
        if (options.vncDisplay) {
            args += listOf("-display", "none", "-serial", "stdio", "-vnc", "127.0.0.1:1")
            if (options.virtioGpu) {
                // Real virtio-gpu device: the guest kernel module must support
                // it; the framebuffer is then served through QEMU's VNC.
                args += listOf("-device", "virtio-gpu-pci")
            }
        } else {
            args += "-nographic"
        }
        if (!options.biosPath.isNullOrBlank()) {
            // UEFI boot path (future disk-based guests); when a BIOS is set,
            // direct kernel artifacts are omitted — the firmware drives boot
            // from the attached disk.
            args += listOf("-bios", options.biosPath)
        }
        args += listOf("-nic", if (options.userNetworking) "user" else "none")
        if (options.biosPath.isNullOrBlank()) {
            args += listOf(
                "-kernel", config.kernelPath,
                "-initrd", config.initrdPath,
                "-append", "console=ttyAMA0",
            )
        }
        val disk = config.diskPath
        if (!disk.isNullOrBlank()) {
            args += listOf(
                "-drive", "if=none,file=$disk,format=raw,id=hd0",
                "-device", "virtio-blk-device,drive=hd0",
            )
        }
        return args
    }
}

/**
 * Process signal mapping for VM lifecycle. Android apps can only signal
 * their OWN child processes — which is exactly what our QEMU process is.
 * SIGSTOP (19) genuinely freezes the whole guest (vCPU + devices); SIGCONT
 * (18) resumes it. Stop destroys the process.
 */
object VmSignals {
    const val SIGSTOP = 19
    const val SIGCONT = 18

    fun suspendCommand(pid: Long): String = "kill -$SIGSTOP $pid"
    fun resumeCommand(pid: Long): String = "kill -$SIGCONT $pid"

    fun isSuspendSignal(command: String): Boolean = command.contains("-$SIGSTOP")
    fun isResumeSignal(command: String): Boolean = command.contains("-$SIGCONT")
}

/** Classification result of the backend detector. */
data class BackendReport(
    val primary: BackendType,
    val kvmReadable: Boolean,
    val kvmPresent: Boolean,
    val hypervisorProp: String?,
    val avfServiceVisible: Boolean?,
    val qemuInstalled: Boolean,
    val qemuBinaryPath: String?,
    val explanation: String,
)

/**
 * Pure classification from probed values. Tested.
 *
 * Priorité demandée : 1) matériel (KVM) si réellement accessible,
 * 2) QEMU TCG si le binaire est installé, 3) incompatibilité claire.
 * AVF est signalé pour information mais n'est jamais sélectionnable par
 * une application tierce.
 */
object BackendClassifier {

    fun classify(
        kvmPresent: Boolean,
        kvmReadable: Boolean,
        hypervisorProp: String?,
        avfServiceVisible: Boolean?,
        qemuInstalled: Boolean,
    ): BackendReport {
        val prop = hypervisorProp
        val avfHint = prop == "1" || prop == "y"
        val primary = when {
            kvmPresent && kvmReadable -> BackendType.KVM
            qemuInstalled -> BackendType.QEMU_TCG
            else -> BackendType.NONE
        }
        val explanation = buildString {
            when (primary) {
                BackendType.KVM ->
                    append("Accélération matérielle disponible (/dev/kvm lisible). Les VM invitées tourneront à vitesse quasi native.")
                BackendType.QEMU_TCG ->
                    append("Virtualisation logicielle QEMU TCG disponible (sans root). Les VM démarrent réellement, mais l'invité est émulé : comptez des démarrages de l'ordre de la minute et des performances limitées.")
                BackendType.AVF ->
                    append("AVF présent sur cet appareil, mais c'est un service système : une application tierce ne peut pas y créer de VM. Hyperdroid ne le sélectionne jamais — installez le moteur QEMU pour lancer des VM réelles.")
                BackendType.NONE ->
                    append("Aucun moteur opérationnel : /dev/kvm n'est pas accessible (normal sans root) et le binaire QEMU n'est pas encore installé. Installez le moteur depuis l'écran Machines virtuelles → Catalogue → Moteur QEMU.")
            }
            if (kvmPresent && !kvmReadable) {
                append(" /dev/kvm existe mais n'est pas lisible par cette application : sur un build user, seul le root peut l'utiliser.")
            }
            if (avfHint) {
                append(" Le bootloader déclare un hyperviseur AVF, mais l'API de création de VM (Microdroid) est un service système : une application tierce ne peut pas l'appeler.")
            }
            avfServiceVisible?.let { visible ->
                if (visible) append(" Service AVF visible par sondage (indicatif, non appelable).")
            }
        }
        return BackendReport(
            primary = primary,
            kvmReadable = kvmReadable,
            kvmPresent = kvmPresent,
            hypervisorProp = prop,
            avfServiceVisible = avfServiceVisible,
            qemuInstalled = qemuInstalled,
            qemuBinaryPath = null,
            explanation = explanation,
        )
    }
}

/**
 * Pure launch guard for real VMs. Real VMs are memory-heavy: unlike the
 * graphical demos, a VM MUST have genuine headroom. Tested.
 */
object VmResourceGuard {
    /** Android itself should keep this much; we never plan to consume below it. */
    const val MIN_HEADROOM_MB = 420

    fun canStart(
        availableBytes: Long,
        requestedRamMb: Int,
        alreadyRunningVmRamMb: Int,
    ): VmGuardDecision {
        val availableMb = (availableBytes / (1024L * 1024L)).toInt() + alreadyRunningVmRamMb
        val needed = requestedRamMb + MIN_HEADROOM_MB
        return if (availableMb >= needed) {
            VmGuardDecision(true, null)
        } else {
            VmGuardDecision(
                false,
                "Mémoire insuffisante pour démarrer la VM en sécurité : $availableMb Mo libres, " +
                    "$needed Mo nécessaires (VM ${requestedRamMb} Mo + réserve système). " +
                    "Réduisez la RAM allouée à la VM ou fermez des applications.",
            )
        }
    }
}

data class VmGuardDecision(val allowed: Boolean, val reason: String?)
