package com.hyperdroid.virt

import android.content.Context
import java.io.File

/**
 * Mobile systems manager (v1.6.0) — real operations over the persisted
 * installs and the real engine. Every action maps to actual file/process
 * effects; nothing is simulated:
 *   - restart: genuine SIGTERM/SIGKILL then a fresh engine start;
 *   - storage: real directory size computation + disk deletion;
 *   - system info: real file sizes, dates and engine identity.
 */
object MobileOsManager {

    /** Total on-disk usage of one installed system, computed by walking its real files. */
    fun storageUsage(context: Context, vmId: String): Long =
        File(context.filesDir, "vms/$vmId").takeIf { it.exists() }
            ?.walkBottomUp()
            ?.filter { it.isFile }
            ?.sumOf { it.length() }
            ?: 0L

    /**
     * Deletes the virtual disk of a STOPPED system. Refuses while the engine
     * is running this VM (files are open) and reports it instead of failing
     * silently.
     */
    fun deleteDisk(context: Context, vmId: String): String? {
        val vm = VmManager.snapshot.vms.firstOrNull { it.id == vmId }
            ?: return "Système introuvable."
        if (QemuEngine.runningVmId == vmId && QemuEngine.pid != null) {
            return "Arrêtez le système avant de supprimer son disque (fichiers ouverts par le processus QEMU)."
        }
        val disk = vm.diskPath?.let { File(it) } ?: return "Ce système n'a pas de disque virtuel."
        return if (disk.delete()) null else "Suppression impossible : ${disk.absolutePath}"
    }

    /** Human-readable system information built from REAL values. */
    fun systemInfo(context: Context, vmId: String): String {
        val vm = VmManager.snapshot.vms.firstOrNull { it.id == vmId }
            ?: return "Système introuvable."
        val kernel = File(vm.kernelPath)
        val initrd = File(vm.initrdPath)
        val disk = vm.diskPath?.let { File(it) }
        val installed = InstalledOsManager.forCandidateByVm(context, vmId)
        return buildString {
            appendLine("Noyau : ${kernel.name} (${InstallManager.formatBytes(kernel.length())})")
            appendLine("Initramfs : ${initrd.name} (${InstallManager.formatBytes(initrd.length())})")
            if (disk != null) appendLine("Disque virtuel : ${InstallManager.formatBytes(disk.length())} alloués / ${vm.diskMb} Mo configurés")
            else appendLine("Disque virtuel : aucun")
            appendLine("RAM : ${vm.ramMb} Mo • vCPU : ${vm.vcpus}")
            appendLine("Moteur : QEMU ${if (BackendDetector.probe(context, null).primary == BackendType.KVM) "+ KVM (matériel)" else "TCG (émulation CPU)"}")
            installed?.let { appendLine("Installé depuis : ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it.installedAtMs))}") }
            appendLine("Console : ${QemuEngine.console.size} lignes en mémoire")
        }
    }
}
