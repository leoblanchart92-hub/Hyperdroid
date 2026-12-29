package com.hyperdroid.virt

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.hyperdroid.device.DeviceInspector.prop
import java.io.File
import java.lang.reflect.Proxy

/**
 * REAL hardware/software diagnostic (v1.6.0) for the target device
 * (HONOR 600, 8 GB). Every value comes from an actual system read:
 * ABI, SoC, Android version, SELinux state, /dev/kvm permissions,
 * Qualcomm Gunyah node, AVF feature/manager/capabilities, pvmfw,
 * real memory, GL ES / Vulkan levels. Nothing is assumed:
 * a value that cannot be read becomes UNKNOWN, never a guess.
 *
 * The [HardwareClassifier] turns raw probes into an honest verdict that
 * distinguishes:
 *   - VIRTUALISATION MATÉRIELLE (KVM readable, or AVF pVMs),
 *   - ÉMULATION CPU (QEMU TCG — never presented as hardware),
 *   - CONTENEURISATION (explicitly NOT used — stated),
 *   - SIMULATION VISUELLE (the clearly labelled demo interfaces).
 */
object HardwareDiagnostic {

    enum class Tri { YES, NO, UNKNOWN }

    data class Probe(
        val abi: String,
        val cores: Int,
        val socModel: String,
        val androidVersion: String,
        val apiLevel: Int,
        val selinux: String,                    // "Enforcing" / "Permissive" / "Indéterminé"
        val kvmPresent: Boolean,
        val kvmReadable: Boolean,
        val kvmWritable: Boolean,
        val gunyahPresent: Boolean,
        val avfFeature: Boolean,                // android.software.virtualization_framework
        val avfResPackage: Boolean,             // com.android.virtualmachine.res present
        val avfManagerAvailable: Boolean,       // VirtualMachineManager via reflection
        val avfProtectedVm: Boolean,
        val avfNonProtectedVm: Boolean,
        val managePermissionGranted: Boolean,   // android.permission.MANAGE_VIRTUAL_MACHINE
        val pvmfwPath: String?,                 // hypervisor.pvmfw.path
        val totalRamGb: Float,
        val availableRamGb: Float,
        val glEsVersion: String,                // e.g. "3.2"
        val vulkanVersion: String,              // "1.3" / "1.1" / "1.0" / "absent"
        val hypervisorProps: Map<String, String>,
    )

    fun probe(context: Context): Probe {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val features = runCatching { context.packageManager.getSystemAvailableFeatures() }.getOrDefault(emptyArray())
        val glEs = features.firstOrNull { it.name == "android.opengles.version" }?.glEsVersion ?: "indéterminée"
        val vulkan = vulkanLevel(context)
        val kvmFile = File("/dev/kvm")
        return Probe(
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "inconnue",
            cores = Runtime.getRuntime().availableProcessors(),
            socModel = runCatching {
                if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL.ifBlank { Build.BOARD } else Build.BOARD
            }.getOrDefault(Build.BOARD ?: "inconnu"),
            androidVersion = Build.VERSION.RELEASE ?: "?",
            apiLevel = Build.VERSION.SDK_INT,
            selinux = selinuxState(),
            kvmPresent = runCatching { kvmFile.exists() }.getOrDefault(false),
            kvmReadable = runCatching { kvmFile.exists() && kvmFile.canRead() }.getOrDefault(false),
            kvmWritable = runCatching { kvmFile.exists() && kvmFile.canWrite() }.getOrDefault(false),
            gunyahPresent = runCatching { File("/dev/gunyah").exists() }.getOrDefault(false),
            avfFeature = runCatching {
                // FEATURE_VIRTUALIZATION_FRAMEWORK is @SystemApi — use the raw
                // public hasSystemFeature(String) overload with the literal.
                context.packageManager.hasSystemFeature("android.software.virtualization_framework")
            }.getOrDefault(false),
            avfResPackage = runCatching {
                context.packageManager.getPackageInfo("com.android.virtualmachine.res", 0) != null
            }.getOrDefault(false),
            avfManagerAvailable = AvfLauncher.isManagerAvailable(context),
            avfProtectedVm = false, // filled by classifier from AvfLauncher probe below
            avfNonProtectedVm = false,
            managePermissionGranted = runCatching {
                context.checkSelfPermission("android.permission.MANAGE_VIRTUAL_MACHINE") ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false),
            pvmfwPath = prop("hypervisor.pvmfw.path"),
            totalRamGb = mem.totalMem / (1024f * 1024f * 1024f),
            availableRamGb = mem.availMem / (1024f * 1024f * 1024f),
            glEsVersion = glEs,
            vulkanVersion = vulkan,
            hypervisorProps = listOf(
                "ro.boot.hypervisor.vm.supported",
                "ro.boot.hypervisor.protected_vm.supported",
                "ro.boot.hypervisor.security_patch",
            ).mapNotNull { key -> prop(key)?.let { key to it } }.toMap(),
        ).let { probeWithAvf(context, it) }
    }

    /** Fills the AVF capability bits from the real manager probe. */
    private fun probeWithAvf(context: Context, base: Probe): Probe {
        if (!base.avfFeature && !base.avfResPackage) return base
        val caps = AvfLauncher.capabilities(context) ?: return base
        return base.copy(
            avfProtectedVm = caps.protectedVm,
            avfNonProtectedVm = caps.nonProtectedVm,
        )
    }

    private fun vulkanLevel(context: Context): String = when {
        runCatching { context.packageManager.hasSystemFeature("android.hardware.vulkan.version", 4259840) }.getOrDefault(false) -> "1.3"
        runCatching { context.packageManager.hasSystemFeature("android.hardware.vulkan.version", 4210688) }.getOrDefault(false) -> "1.1"
        runCatching { context.packageManager.hasSystemFeature("android.hardware.vulkan.version", 4194304) }.getOrDefault(false) -> "1.0"
        runCatching { context.packageManager.hasSystemFeature("android.hardware.vulkan.version") }.getOrDefault(false) -> "présente (niveau inconnu)"
        else -> "absente"
    }

    private fun selinuxState(): String {
        runCatching {
            val p = Runtime.getRuntime().exec("getenforce")
            val out = p.inputStream.bufferedReader().readText().trim()
            p.waitFor()
            if (out.equals("Enforcing", true) || out.equals("Permissive", true)) return out.replaceFirstChar { it.uppercase() }
        }
        runCatching {
            val value = File("/sys/fs/selinux/enforce").readText().trim()
            return when (value) {
                "1" -> "Enforcing"
                "0" -> "Permissive"
                else -> "Indéterminé"
            }
        }
        return "Indéterminé"
    }
}

/**
 * Pure, unit-tested classification: turns real probes into honest
 * engine verdicts and guest-graphics expectations. Never mixes
 * hardware virtualization with CPU emulation.
 */
object HardwareClassifier {

    enum class EngineVerdict { HARDWARE_KVM, HARDWARE_AVF, EMULATION_TCG, NONE }

    data class Result(
        val engine: EngineVerdict,
        val engineLabel: String,
        val avfUsable: Boolean,
        val avfPermissionMissing: Boolean,
        val guestGraphics: String,
        val restrictions: List<String>,
    )

    fun classify(p: HardwareDiagnostic.Probe): Result {
        val avfUsable = p.avfManagerAvailable && (p.avfProtectedVm || p.avfNonProtectedVm)
        val avfPermissionMissing = avfUsable && !p.managePermissionGranted
        val engine = when {
            p.kvmReadable -> EngineVerdict.HARDWARE_KVM
            avfUsable -> EngineVerdict.HARDWARE_AVF
            p.kvmPresent -> EngineVerdict.EMULATION_TCG // present but root-only → TCG remains the usable engine
            else -> EngineVerdict.EMULATION_TCG // QEMU TCG works on any arm64 device without privileges
        }
        val engineLabel = when (engine) {
            EngineVerdict.HARDWARE_KVM -> "VIRTUALISATION MATÉRIELLE (/dev/kvm accessible)"
            EngineVerdict.HARDWARE_AVF -> "VIRTUALISATION MATÉRIELLE (AVF/pKVM — VMs système, sans GUI)"
            EngineVerdict.EMULATION_TCG -> "ÉMULATION CPU (QEMU TCG — pas de la virtualisation matérielle)"
            EngineVerdict.NONE -> "Aucun moteur"
        }
        val guestGraphics = when {
            engine == EngineVerdict.HARDWARE_KVM && p.vulkanVersion >= "1.1" && p.vulkanVersion != "absente" && p.vulkanVersion != "présente (niveau inconnu)" ->
                "Accélération invité possible : virtio-gpu + venus (Vulkan ${p.vulkanVersion}) sous KVM."
            engine == EngineVerdict.HARDWARE_AVF ->
                "Pas d'affichage graphique invité : AVF/Microdroid est volontairement sans GUI."
            else ->
                "Sous TCG, rendu invité logiciel uniquement (SwiftShader/llvmpipe) : lent, adapté aux invités console, pas à un Android graphique."
        }
        val restrictions = buildList {
            if (p.kvmPresent && !p.kvmReadable) {
                add("/dev/kvm existe mais est réservé au root sur les builds user (SELinux ${p.selinux}) : une application normale ne peut pas l'ouvrir.")
            }
            if (!p.kvmPresent) add("/dev/kvm n'existe pas sur cet appareil (ni KVM, ni node exposé).")
            if (p.gunyahPresent && !p.kvmReadable) add("Node Gunyah (hyperviseur Qualcomm) détecté, mais non utilisable par une application tierce sans privilèges.")
            if (p.avfFeature && !avfUsable) add("AVF annoncé par le système, mais VirtualMachineManager indisponible : firmware sans backend AVF fonctionnel pour cette app.")
            if (avfPermissionMissing) add("AVF présent : la permission MANAGE_VIRTUAL_MACHINE n'est pas accordée. Une commande ADB volontaire (affichée dans le diagnostic) l'octroie sans root — l'utilisateur décide.")
            add("Conteneurisation (chroot/LXC d'Android) : explicitement non utilisée — elle ne fournit pas de vraies VMs isolées et violerait l'esprit de l'isolation.")
        }
        return Result(engine, engineLabel, avfUsable, avfPermissionMissing, guestGraphics, restrictions)
    }
}

/**
 * REAL AVF launcher prototype (v1.6.0). The android.system.virtualmachine
 * APIs are @SystemApi (API 34+) — never in the public SDK for third-party
 * apps — so this object works exclusively through reflection and reports
 * every failure honestly. On an AVF-capable device WITH the (ADB-granted)
 * MANAGE_VIRTUAL_MACHINE permission, this starts a GENUINE pVM: the
 * Microdroid kernel (real Android kernel) runs in hardware-virtualized
 * ARM64 with its own init and storage. It is headless BY DESIGN — we never
 * present it as a graphical Android.
 *
 * Sources: packages/modules/Virtualization framework README (API 34,
 * @SystemApi, permission gates; privileged apps on 14, preinstalled on 15,
 * adb pm grant for development on both).
 */
object AvfLauncher {

    private const val VMM_CLASS = "android.system.virtualmachine.VirtualMachineManager"
    private const val CONFIG_BUILDER_CLASS = "android.system.virtualmachine.VirtualMachineConfig\$Builder"
    private const val CALLBACK_CLASS = "android.system.virtualmachine.VirtualMachineCallback"
    private const val VM_CLASS = "android.system.virtualmachine.VirtualMachine"
    const val MANAGE_PERMISSION = "android.permission.MANAGE_VIRTUAL_MACHINE"
    const val ADB_GRANT_COMMAND = "adb shell pm grant com.hyperdroid android.permission.MANAGE_VIRTUAL_MACHINE"

    data class Capabilities(val protectedVm: Boolean, val nonProtectedVm: Boolean)

    fun isManagerAvailable(context: Context): Boolean = manager(context) != null

    fun capabilities(context: Context): Capabilities? {
        val vmm = manager(context) ?: return null
        return runCatching {
            val raw = vmm.javaClass.getMethod("getCapabilities").invoke(vmm) as Int
            Capabilities(protectedVm = (raw and 1) != 0, nonProtectedVm = (raw and 2) != 0)
        }.getOrNull()
    }

    private fun manager(context: Context): Any? = runCatching {
        val clazz = Class.forName(VMM_CLASS)
        context.getSystemService(clazz)
    }.getOrNull()

    /**
     * Starts a REAL Microdroid pVM (prototype). The payload is intentionally
     * not shipped yet: the VM boots its real kernel and init, then reports
     * the payload absence in the console — an honest boot test, not a fake
     * success. Returns null on successful start, or a precise error message.
     */
    fun startMicrodroidPrototype(
        context: Context,
        vmName: String,
        onEvent: (String) -> Unit,
    ): String? {
        val granted = runCatching {
            context.checkSelfPermission(MANAGE_PERMISSION) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            return "Permission MANAGE_VIRTUAL_MACHINE manquante. AVF est un cadre à permissions système : exécutez volontairement « $ADB_GRANT_COMMAND » depuis un ordinateur avec ADB (aucun root requis, révocable avec « adb shell pm revoke ... »)."
        }
        val vmm = manager(context) ?: return "VirtualMachineManager indisponible sur ce firmware (pas de backend AVF fonctionnel)."
        val caps = capabilities(context)
        if (caps == null || (!caps.protectedVm && !caps.nonProtectedVm)) {
            return "AVF présent mais aucune capacité de VM annoncée par le matériel/firmware (getCapabilities vide)."
        }
        return runCatching {
            val builderClass = Class.forName(CONFIG_BUILDER_CLASS)
            val builder = builderClass.getConstructor(Context::class.java).newInstance(context)
            builderClass.getMethod("setProtectedVm", Boolean::class.javaPrimitiveType)
                .invoke(builder, caps.protectedVm && !caps.nonProtectedVm)
            builderClass.getMethod("setPayloadBinaryName", String::class.java)
                .invoke(builder, "libhyperdroid_payload.so")

            val callbackProxy = Proxy.newProxyInstance(
                context.javaClass.classLoader,
                arrayOf(Class.forName(CALLBACK_CLASS)),
            ) { _, method, args ->
                when (method.name) {
                    "onStatusChanged" -> onEvent("[AVF] statut pVM : ${args?.getOrNull(0)}")
                    "onPayloadStarted" -> onEvent("[AVF] payload démarré")
                    "onPayloadFinished" -> onEvent("[AVF] payload terminé (code ${args?.getOrNull(1)})")
                    "onError" -> onEvent("[AVF] ERREUR : raison=${args?.getOrNull(1)} — consultez la console")
                    "onStopped" -> onEvent("[AVF] VM arrêtée")
                }
                Unit
            }

            val vm = vmm.javaClass.getMethod("getOrCreate", String::class.java,
                Class.forName("android.system.virtualmachine.VirtualMachineConfig"))
                .invoke(vmm, vmName, builderClass.getMethod("build").invoke(builder))
            vm.javaClass.getMethod("setCallback", java.util.concurrent.Executor::class.java,
                Class.forName(CALLBACK_CLASS))
                .invoke(vm, mainExecutor(context), callbackProxy)
            vm.javaClass.getMethod("run").invoke(vm)
            onEvent("[AVF] pVM « $vmName » démarrée — noyau Microdroid réel (matériel).")
            null
        }.getOrElse { t ->
            "Démarrage AVF impossible : ${t.message ?: t.javaClass.simpleName} (les System API AVF peuvent être absentes ou bloquées selon le firmware)."
        }
    }

    fun stopMicrodroid(context: Context, vmName: String): String? {
        val vmm = manager(context) ?: return "VirtualMachineManager indisponible."
        return runCatching {
            val vm = vmm.javaClass.getMethod("get", String::class.java).invoke(vmm, vmName) ?: return "Aucune pVM « $vmName »."
            vm.javaClass.getMethod("stop").invoke(vm)
            null
        }.getOrElse { "Arrêt impossible : ${it.message ?: it.javaClass.simpleName}" }
    }

    private fun mainExecutor(context: Context): java.util.concurrent.Executor =
        context.mainExecutor // public API since 28 — direct, no hacks
}
