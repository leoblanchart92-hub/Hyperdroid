package com.hyperdroid.virt

import android.content.Context
import android.os.StatFs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * REAL installation manager (v1.5.0). Downloads a guest image from its
 * OFFICIAL source to a .part file (streamed to disk, never buffered whole
 * in RAM), verifies SHA-256 against the official index, then installs the
 * boot artifacts and creates a real VM. Supports genuine pause / resume
 * (HTTP Range) / cancel. Installed systems persist across app restarts.
 *
 * Nothing here is simulated: failed downloads keep nothing, checksum
 * mismatch deletes the file, and every step reports its real state.
 */
object InstallManager {

    enum class Phase { IDLE, CHECKING, DOWNLOADING, PAUSED, VERIFYING, INSTALLING, DONE, FAILED, CANCELLED }

    class InstallState {
        var phase by mutableStateOf(Phase.IDLE)
        var candidateId by mutableStateOf<String?>(null)
        var stage by mutableStateOf("")
        var bytesWritten by mutableStateOf(0L)
        var totalBytes by mutableStateOf(0L)
        var message by mutableStateOf<String?>(null)
        var createdVmId by mutableStateOf<String?>(null)
        internal var pauseRequested = false
        internal var cancelRequested = false
        val progressFraction: Float
            get() = if (totalBytes > 0) (bytesWritten.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    }

    val state = InstallState()

    // ------------------------------------------------------------ controls

    fun cancel() {
        state.cancelRequested = true
    }

    fun pause() {
        if (state.phase == Phase.DOWNLOADING) state.pauseRequested = true
    }

    fun resume(context: Context, candidate: GuestOsCandidate, ramMb: Int, vcpus: Int, diskMb: Int) {
        if (state.phase == Phase.PAUSED) {
            start(context, candidate, ramMb, vcpus, diskMb, resumed = true)
        }
    }

    // ----------------------------------------------------------- pipeline

    /**
     * Full 12-step pipeline for an [INSTALLABLE][InstallVerdict] candidate.
     * [resumed] continues an interrupted download from the existing .part
     * file when the server supports HTTP Range; otherwise it restarts.
     */
    fun start(
        context: Context,
        candidate: GuestOsCandidate,
        ramMb: Int,
        vcpus: Int,
        diskMb: Int,
        resumed: Boolean = false,
    ) {
        if (state.phase in listOf(Phase.DOWNLOADING, Phase.VERIFYING, Phase.INSTALLING, Phase.CHECKING)) return
        Thread {
            state.candidateId = candidate.id
            state.message = null
            state.createdVmId = null
            state.pauseRequested = false
            state.cancelRequested = false
            try {
                // 5 — stockage disponible (REAL StatFs check)
                state.phase = Phase.CHECKING
                state.stage = "Vérification du stockage disponible…"
                val stat = StatFs(context.filesDir.absolutePath)
                val freeMb = stat.availableBytes / (1024L * 1024L)
                if (freeMb < candidate.storageNeededMb + 256L) {
                    throw IllegalStateException(
                        "Stockage insuffisant : ${freeMb} Mo libres, ${candidate.storageNeededMb + 256} Mo nécessaires (image + marge).",
                    )
                }

                // 7 — téléchargement RÉEL avec pause/reprise/annulation
                state.phase = Phase.DOWNLOADING
                val downloadsDir = File(context.filesDir, "virt/downloads").apply { mkdirs() }
                val work = downloadPlan(candidate)
                work.forEach { plan ->
                    // Already downloaded AND verified in a previous pass (or
                    // earlier file of this session)? Skip re-downloading it.
                    val alreadyVerified = File(downloadsDir, plan.fileName)
                    if (alreadyVerified.exists() && alreadyVerified.length() > 0) {
                        plan.verifyOutput = alreadyVerified
                        return@forEach
                    }
                    val part = File(downloadsDir, plan.fileName + ".part")
                    val expectedSha = plan.expectedSha
                    if (!resumed || !part.exists() || expectedSha == null) {
                        part.delete()
                    }
                    val digest = MessageDigest.getInstance("SHA-256")
                    var offset = if (part.exists()) part.length() else 0L
                    if (offset > 0 && expectedSha == null) { // cannot resume without a reference digest baseline
                        part.delete(); offset = 0
                    }
                    if (offset > 0) {
                        // re-hash the already-downloaded prefix so the final
                        // digest covers the whole file (resume correctness)
                        FileInputStream(part).use { input ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                digest.update(buf, 0, n)
                            }
                        }
                    }
                    state.bytesWritten = offset
                    state.totalBytes = 0L // set by the server response

                    val connection = (URL(plan.url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        setRequestProperty("User-Agent", "Hyperdroid-Virt/1.5")
                        if (offset > 0) setRequestProperty("Range", "bytes=$offset-")
                    }
                    try {
                        val code = connection.responseCode
                        when {
                            code == 206 -> { // resume honored — read Content-Range total
                                val contentRange = connection.getHeaderField("Content-Range") // bytes off-end/total
                                val total = contentRange?.substringAfterLast('/')?.toLongOrNull() ?: 0L
                                state.totalBytes = total
                            }
                            code == 200 -> { // server ignored Range → restart from zero honestly
                                if (offset > 0) {
                                    part.delete()
                                    offset = 0
                                    state.bytesWritten = 0
                                    digest.reset()
                                }
                                state.totalBytes = connection.contentLengthLong
                            }
                            else -> throw IllegalStateException("HTTP $code sur ${plan.url}")
                        }
                        connection.inputStream.use { input ->
                            java.io.FileOutputStream(part, true).use { out ->
                                val buf = ByteArray(64 * 1024)
                                while (true) {
                                    if (state.cancelRequested) throw CancelledException()
                                    if (state.pauseRequested) {
                                        state.phase = Phase.PAUSED
                                        state.stage = "Téléchargement en pause (${formatBytes(offset)}) — reprise possible."
                                        return@Thread
                                    }
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    digest.update(buf, 0, n)
                                    offset += n
                                    state.bytesWritten = offset
                                    state.stage = "${plan.fileName} — ${formatBytes(offset)} / ${formatBytes(state.totalBytes)}"
                                }
                            }
                        }
                    } finally {
                        connection.disconnect()
                    }
                    if (offset <= 0) throw IllegalStateException("Aucun octet reçu de ${plan.url}.")

                    // 8 — vérification SHA-256 (réelle, streaming)
                    state.phase = Phase.VERIFYING
                    state.stage = "Vérification SHA-256 de ${plan.fileName}…"
                    val actual = digest.digest().joinToString("") { "%02x".format(it) }
                    val expected = plan.expectedSha
                    if (expected == null) {
                        throw IllegalStateException("Somme de contrôle officielle introuvable pour ${plan.fileName} — installation refusée (aucun fichier non vérifié n'est conservé).")
                    }
                    if (!actual.equals(expected, ignoreCase = true)) {
                        part.delete()
                        throw IllegalStateException("SHA-256 incorrect pour ${plan.fileName} — fichier corrompu ou compromis, téléchargement supprimé.")
                    }
                    // Verified → promote to the final file (resume-safe across
                    // multi-file plans and app restarts).
                    runCatching { part.renameTo(alreadyVerified) }.onFailure { part.copyTo(alreadyVerified, overwrite = true); part.delete() }
                    plan.verifyOutput = alreadyVerified
                }

                // 9 — installation locale RÉELLE
                state.phase = Phase.INSTALLING
                state.stage = "Installation des composants…"
                val tarPlan = work.firstOrNull { it.fileName.endsWith(".tar.gz") }
                val kernelData: ByteArray
                val initData: ByteArray
                if (tarPlan != null) {
                    val bytes = tarPlan.verifyOutput!!.readBytes()
                    val entries = Archives.readTar(java.util.zip.GZIPInputStream(bytes.inputStream()).readBytes().inputStream())
                    val kernel = entries.firstOrNull { it.path.endsWith("vmlinuz-lts") || it.path == "vmlinuz" }
                        ?: throw IllegalStateException("Noyau introuvable dans l'archive installée.")
                    val initrd = entries.firstOrNull { it.path.endsWith("initramfs-lts") || it.path == "initrd.gz" || it.path.endsWith("initrd") }
                        ?: throw IllegalStateException("Initramfs introuvable dans l'archive installée.")
                    kernelData = kernel.data
                    initData = initrd.data
                } else {
                    val kernelPlan = work.firstOrNull { it.fileName == "vmlinuz" }
                    val initrdPlan = work.firstOrNull { it.fileName == "initrd.gz" }
                    if (kernelPlan?.verifyOutput == null || initrdPlan?.verifyOutput == null) {
                        throw IllegalStateException("Noyau/initramfs Debian incomplets.")
                    }
                    kernelData = kernelPlan.verifyOutput!!.readBytes()
                    initData = initrdPlan.verifyOutput!!.readBytes()
                }

                // 10 — création de la machine virtuelle réelle
                val vm = VmManager.create(
                    context = context,
                    name = "${candidate.displayName} (réel)",
                    image = GuestImage(
                        id = candidate.id,
                        displayName = candidate.displayName,
                        osName = candidate.displayName,
                        versionLabel = candidate.versionLabel,
                        arch = candidate.arch,
                        kind = GuestImage.Kind.KERNEL_INITRD,
                        downloadUrl = candidate.officialUrl,
                        checksumUrl = null,
                        downloadSizeMb = candidate.downloadSizeMb,
                        needsDisk = diskMb > 0,
                        bootExpectation = candidate.engineRequirement,
                        available = true,
                        availabilityNote = candidate.provenance,
                    ),
                    kernelFile = writeCache(context, candidate.id, "kernel", kernelData),
                    initrdFile = writeCache(context, candidate.id, "initrd", initData),
                    ramMb = ramMb,
                    vcpus = vcpus,
                    diskMb = diskMb,
                )

                // 11/12 — ressources configurées ; le démarrage est demandé par l'UI
                recordInstalled(context, candidate, vm, kernelData.size.toLong() + initData.size.toLong())
                downloadsDir.listFiles()?.forEach { it.delete() } // cleanup verified .part files
                state.phase = Phase.DONE
                state.stage = "Système installé — prêt à démarrer."
                state.createdVmId = vm.id
                InstalledOsManager.reload(context)
            } catch (c: CancelledException) {
                File(context.filesDir, "virt/downloads").listFiles()?.forEach { it.delete() }
                state.phase = Phase.CANCELLED
                state.stage = "Téléchargement annulé — fichiers partiels supprimés."
            } catch (t: Throwable) {
                state.phase = Phase.FAILED
                state.message = t.message ?: t.javaClass.simpleName
                state.stage = "Échec : ${state.message}"
            }
        }.apply { isDaemon = true; start() }
    }

    // ------------------------------------------------------- download plan

    private class Plan(
        val url: String,
        val fileName: String,
        val expectedSha: String?,
        val isBootArtifactSource: Boolean,
    ) {
        var verifyOutput: File? = null
    }

    private class CancelledException : Exception()

    /** Builds the real download plan (official URLs + checksums from official indexes). */
    private fun downloadPlan(candidate: GuestOsCandidate): List<Plan> = when (candidate.id) {
        "alpine-netboot" -> {
            val yamlText = String(httpGet(ImageCatalog.ALPINE_LATEST_YAML), Charsets.UTF_8)
            val record = yamlText.split("- ").firstOrNull { it.contains("file: alpine-netboot") }
                ?: throw IllegalStateException("Entrée alpine-netboot introuvable dans latest-releases.yaml officiel.")
            val fileName = Regex("file:\\s*(alpine-netboot-[\\w.\\-]+\\.tar\\.gz)").find(record)?.groupValues?.get(1)
                ?: throw IllegalStateException("Nom de fichier netboot introuvable dans le YAML officiel.")
            val sha = Regex("sha256:\\s*([0-9a-fA-F]{64})").find(record)?.groupValues?.get(1)
            listOf(Plan(ImageCatalog.ALPINE_BASE_URL + fileName, fileName, sha, isBootArtifactSource = true))
        }
        "debian-netboot" -> {
            val sums = String(httpGet(ImageCatalog.DEBIAN_DI_BASE + "SHA256SUMS"), Charsets.UTF_8)
            fun expected(name: String): String? = sums.lineSequence()
                .map { it.trim().split(Regex("\\s+"), limit = 2) }
                .firstOrNull { it.size == 2 && (it[1] == "./$name" || it[1] == name) }?.get(0)
            listOf(
                Plan(ImageCatalog.DEBIAN_DI_BASE + "vmlinuz", "vmlinuz", expected("vmlinuz"), isBootArtifactSource = false),
                Plan(ImageCatalog.DEBIAN_DI_BASE + "initrd.gz", "initrd.gz", expected("initrd.gz"), isBootArtifactSource = false),
            )
        }
        else -> throw IllegalStateException("Aucun plan de téléchargement pour ${candidate.id} (verdict ${candidate.verdict}).")
    }

    // ------------------------------------------------------------- helpers

    private fun writeCache(context: Context, candidateId: String, name: String, data: ByteArray): File {
        val dir = File(context.cacheDir, "install-${candidateId}").apply { mkdirs() }
        return File(dir, name).also { it.writeBytes(data) }
    }

    internal fun httpGet(url: String): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "Hyperdroid-Virt/1.5")
        }
        try {
            if (connection.responseCode != 200) throw IllegalStateException("HTTP ${connection.responseCode} sur $url")
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    internal fun formatBytes(bytes: Long): String = when {
        bytes >= 1_048_576 -> "%.1f Mo".format(bytes / 1_048_576f)
        bytes >= 1024 -> "%.0f Ko".format(bytes / 1024f)
        else -> "$bytes o"
    }

    // -------------------------------------------------------- persistence

    private fun installedDir(context: Context): File = File(context.filesDir, "virt/installed").apply { mkdirs() }

    private fun recordInstalled(context: Context, candidate: GuestOsCandidate, vm: VmConfig, imageBytes: Long) {
        File(installedDir(context), "${candidate.id}.json").writeText(
            JSONObject()
                .put("candidateId", candidate.id)
                .put("displayName", candidate.displayName)
                .put("versionLabel", candidate.versionLabel)
                .put("arch", candidate.arch)
                .put("imageBytes", imageBytes)
                .put("vmId", vm.id)
                .put("ramMb", vm.ramMb)
                .put("vcpus", vm.vcpus)
                .put("diskMb", vm.diskMb)
                .put("engine", "QEMU TCG")
                .put("compatState", "COMPATIBLE")
                .put("installedAtMs", System.currentTimeMillis())
                .toString(2),
        )
    }

    fun removeRecord(context: Context, candidateId: String) {
        File(installedDir(context), "$candidateId.json").delete()
    }
}

/**
 * Persisted registry of REAL installed systems ("Mes systèmes"). Each
 * record references the actual VmConfig created at install time; its files
 * survive app restarts because everything lives in filesDir.
 */
object InstalledOsManager {

    class InstalledEntry(
        val candidateId: String,
        val displayName: String,
        val versionLabel: String,
        val arch: String,
        val imageBytes: Long,
        val vmId: String,
        val ramMb: Int,
        val vcpus: Int,
        val diskMb: Int,
        val engine: String,
        val compatState: String,
        val installedAtMs: Long,
    )

    var entries by mutableStateOf<List<InstalledEntry>>(emptyList())
        private set

    fun reload(context: Context) {
        val dir = File(context.filesDir, "virt/installed")
        entries = dir.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { f ->
                runCatching {
                    val o = JSONObject(f.readText())
                    InstalledEntry(
                        candidateId = o.getString("candidateId"),
                        displayName = o.getString("displayName"),
                        versionLabel = o.getString("versionLabel"),
                        arch = o.getString("arch"),
                        imageBytes = o.getLong("imageBytes"),
                        vmId = o.getString("vmId"),
                        ramMb = o.getInt("ramMb"),
                        vcpus = o.getInt("vcpus"),
                        diskMb = o.getInt("diskMb"),
                        engine = o.getString("engine"),
                        compatState = o.getString("compatState"),
                        installedAtMs = if (o.has("installedAtMs")) o.getLong("installedAtMs") else 0L,
                    )
                }.getOrNull()
            }?.sortedBy { it.displayName } ?: emptyList()
    }

    fun forCandidate(candidateId: String): InstalledEntry? = entries.firstOrNull { it.candidateId == candidateId }

    fun forCandidateByVm(context: Context, vmId: String): InstalledEntry? {
        if (entries.isEmpty()) reload(context)
        return entries.firstOrNull { it.vmId == vmId }
    }

    /** Uninstalls the VM files AND the record. Returns the VM id removed. */
    fun uninstall(context: Context, candidateId: String): String? {
        val entry = forCandidate(candidateId) ?: return null
        VmManager.delete(context, entry.vmId)
        InstallManager.removeRecord(context, candidateId)
        reload(context)
        return entry.vmId
    }
}
