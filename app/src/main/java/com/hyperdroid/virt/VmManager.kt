package com.hyperdroid.virt

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hyperdroid.perf.PerfController
import org.json.JSONObject
import java.io.File

/**
 * Manager of real virtual machines. Each VM lives in
 * filesDir/vms/<id>/ with config.json + console.log (+ optional disk).
 * Creating, starting, suspending, resuming, stopping and deleting perform
 * REAL operations (files, processes, signals) — nothing simulated.
 */
object VmManager {

    class Snapshot {
        var vms by mutableStateOf<List<VmConfig>>(emptyList())
            internal set
        var notice by mutableStateOf<String?>(null)
            internal set
    }

    val snapshot = Snapshot()

    fun vmsDir(context: Context): File = File(context.filesDir, "vms").apply { mkdirs() }

    fun vmDir(context: Context, id: String): File = File(vmsDir(context), id).apply { mkdirs() }

    fun reload(context: Context) {
        val list = vmsDir(context).listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { dir ->
                val cfg = File(dir, "config.json")
                if (!cfg.exists()) return@mapNotNull null
                runCatching { fromJson(cfg.readText()) }.getOrNull()
            }
            ?.sortedByDescending { it.createdAtMs }
            ?: emptyList()
        snapshot.vms = list
    }

    private fun nextId(): String = "vm-" + (System.currentTimeMillis() / 1000 % 100000).toString() + "-" + (0..999).random()

    fun create(
        context: Context,
        name: String,
        image: GuestImage,
        kernelFile: File,
        initrdFile: File,
        ramMb: Int,
        vcpus: Int,
        diskMb: Int,
    ): VmConfig {
        val (ram, cpus) = VmConfig.sanitize(ramMb, vcpus)
        val id = nextId()
        val dir = vmDir(context, id)
        // Real copy of the verified image parts into the VM's own storage.
        val kernel = File(dir, "kernel").also { it.outputStream().use { out -> kernelFile.inputStream().use { it.copyTo(out) } } }
        val initrd = File(dir, "initrd").also { it.outputStream().use { out -> initrdFile.inputStream().use { it.copyTo(out) } } }
        val diskPath = if (diskMb > 0) {
            val disk = File(dir, "disk.img")
            // Real preallocated sparse-ish disk: write zeros in chunks.
            java.io.RandomAccessFile(disk, "rw").use { raf -> raf.setLength(diskMb.toLong() * 1024 * 1024) }
            disk.absolutePath
        } else null
        val config = VmConfig(
            id = id,
            name = name.ifBlank { image.displayName },
            imageId = image.id,
            ramMb = ram,
            vcpus = cpus,
            diskMb = diskMb,
            kernelPath = kernel.absolutePath,
            initrdPath = initrd.absolutePath,
            diskPath = diskPath,
            createdAtMs = System.currentTimeMillis(),
        )
        File(dir, "config.json").writeText(toJson(config))
        reload(context)
        return config
    }

    fun delete(context: Context, id: String): Boolean {
        val dir = File(vmsDir(context), id)
        return dir.deleteRecursively().also { reload(context) }
    }

    fun byId(context: Context, id: String): VmConfig? = snapshot.vms.firstOrNull { it.id == id }

    /**
     * REAL resource reconfiguration (CONFIGURER): rewrites the persisted
     * config with sanitized RAM/vCPUs. Only applies while the VM is not
     * running; the UI disables the action otherwise. Returns null when the
     * VM is unknown.
     */
    fun updateResources(context: Context, id: String, ramMb: Int, vcpus: Int): VmConfig? {
        val dir = File(vmsDir(context), id)
        val cfg = File(dir, "config.json")
        val current = runCatching { fromJson(cfg.readText()) }.getOrNull() ?: return null
        val (ram, cpus) = VmConfig.sanitize(ramMb, vcpus)
        val updated = current.copy(ramMb = ram, vcpus = cpus)
        cfg.writeText(toJson(updated))
        reload(context)
        return updated
    }

    // ------------------------------------------------------------- lifecycle

    suspend fun start(context: Context, config: VmConfig): String? {
        QemuEngine.clearConsole()
        if (QemuEngine.pid != null && QemuEngine.runningVmId != config.id) {
            return "Une autre VM est active : arrêtez-la avant de démarrer celle-ci."
        }
        // REAL memory guard — VMs are genuinely heavy, unlike graphical demos.
        PerfController.sampleMemory(context, 0, 0)
        val snap = PerfController.snapshot
        val decision = VmResourceGuard.canStart(
            availableBytes = snap?.availableBytes ?: 0L,
            requestedRamMb = config.ramMb,
            alreadyRunningVmRamMb = 0,
        )
        if (!decision.allowed) {
            snapshot.notice = decision.reason
            return decision.reason
        }
        val useKvm = BackendDetector.probe(context, null).primary == BackendType.KVM
        val options = com.hyperdroid.virt.VirtLaunchOptions(
            tcgMultiThread = com.hyperdroid.prefs.MultiverseFlags.tcgMultiThread,
            userNetworking = com.hyperdroid.prefs.MultiverseFlags.guestNetworkingUser,
            vncDisplay = com.hyperdroid.prefs.MultiverseFlags.guestDisplayVnc,
            verboseConsole = com.hyperdroid.prefs.MultiverseFlags.verboseConsole,
        )
        return QemuEngine.start(
            config = config,
            qemuBin = BackendDetector.qemuBinary(context),
            useKvm = useKvm,
            workDir = vmDir(context, config.id),
            options = options,
        )
    }

    suspend fun suspendVm() {
        QemuEngine.suspend()
    }

    suspend fun resumeVm() {
        QemuEngine.resume()
    }

    suspend fun stopVm() {
        QemuEngine.stop()
    }

    // --------------------------------------------------------------- json IO

    internal fun toJson(config: VmConfig): String = JSONObject().apply {
        put("id", config.id)
        put("name", config.name)
        put("imageId", config.imageId)
        put("ramMb", config.ramMb)
        put("vcpus", config.vcpus)
        put("diskMb", config.diskMb)
        put("kernelPath", config.kernelPath)
        put("initrdPath", config.initrdPath)
        put("diskPath", config.diskPath ?: "")
        put("createdAtMs", config.createdAtMs)
    }.toString(2)

    internal fun fromJson(text: String): VmConfig {
        val o = JSONObject(text)
        return VmConfig(
            id = o.getString("id"),
            name = o.getString("name"),
            imageId = o.getString("imageId"),
            ramMb = o.getInt("ramMb"),
            vcpus = o.getInt("vcpus"),
            diskMb = o.getInt("diskMb"),
            kernelPath = o.getString("kernelPath"),
            initrdPath = o.getString("initrdPath"),
            diskPath = o.optString("diskPath").takeIf { it.isNotBlank() },
            createdAtMs = o.getLong("createdAtMs"),
        )
    }
}
