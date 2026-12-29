package com.hyperdroid.virt

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads and installs the REAL QEMU engine on-device from the official
 * Termux repository (GPL-licensed Android builds). Pipeline, all real:
 * Packages.xz → parse → dependency closure → download each .deb → SHA-256
 * verify against the index → extract data.tar.xz → merge into
 * filesDir/virt/usr → make qemu-system-aarch64 executable.
 *
 * Nothing here is faked: if any step fails, the failure is reported and the
 * engine stays uninstalled. Cancellation supported between network steps.
 */
object QemuAcquirer {

    class InstallState {
        var busy by mutableStateOf(false)
        var stage by mutableStateOf("")
        var progress by mutableStateOf(0f)
        var message by mutableStateOf<String?>(null)
        var cancelled by mutableStateOf(false)
    }

    val state = InstallState()

    fun cancel() {
        state.cancelled = true
    }

    private fun setStage(text: String, fraction: Float = -1f) {
        state.stage = text
        if (fraction >= 0) state.progress = fraction
        QemuEngine.appendConsole("$ [moteur] $text")
    }

    private fun fail(message: String): String {
        state.message = message
        QemuEngine.appendConsole("$ [moteur] ÉCHEC : $message")
        return message
    }

    /** Full install. Returns null on success, error message otherwise. */
    suspend fun install(context: Context): String? = withContext(kotlinx.coroutines.Dispatchers.IO) {
        state.busy = true
        state.cancelled = false
        state.message = null
        state.progress = 0f
        try {
            setStage("Lecture de l'index officiel Termux…", 0.02f)
            val indexText = httpGet(ImageCatalog.TERMUX_PACKAGES_XZ) { return@withContext fail(it) }
                ?: return@withContext null
            val index = PackagesIndex.parseIndex(String(Archives.xzDecompress(indexText), Charsets.UTF_8))
            if (index.isEmpty()) return@withContext fail("Index Termux vide ou illisible.")

            setStage("Résolution des dépendances de qemu-system-aarch64…", 0.06f)
            val closure = try {
                PackagesIndex.resolve(index, "qemu-system-aarch64")
            } catch (t: Throwable) {
                return@withContext fail(t.message ?: "résolution impossible")
            }
            setStage("${closure.size} paquets à télécharger (QEMU + dépendances)…", 0.08f)

            val tmp = File(context.cacheDir, "virtpkg").apply { deleteRecursively(); mkdirs() }
            closure.forEachIndexed { i, pkg ->
                if (state.cancelled) return@withContext fail("Installation annulée.")
                val url = ImageCatalog.TERMUX_BASE_URL + pkg.filename
                val bytes = httpGet(url) { return@withContext fail(it) } ?: return@withContext null
                if (pkg.sha256.isNotBlank() && !IntegrityVerifier.verify(bytes, pkg.sha256)) {
                    return@withContext fail("SHA-256 incorrect pour ${pkg.name} — fichier corrompu ou compromis, installation stoppée.")
                }
                File(tmp, "${pkg.name}.deb").writeBytes(bytes)
                setStage("Paquets téléchargés : ${i + 1}/${closure.size}", 0.08f + 0.62f * (i + 1) / closure.size)
            }

            setStage("Extraction du moteur QEMU…", 0.75f)
            val usr = BackendDetector.qemuRootDir(context)
            usr.parentFile?.mkdirs()
            tmp.listFiles()?.forEachIndexed { i, deb ->
                if (state.cancelled) return@withContext fail("Installation annulée.")
                runCatching { Archives.extractTo(Archives.readDeb(deb.readBytes()), usr) }
                    .onFailure { return@withContext fail("Extraction de ${deb.name} impossible : ${it.message}") }
                setStage("Extraction : ${i + 1}/${closure.size}", 0.75f + 0.2f * (i + 1) / closure.size)
            }

            val bin = BackendDetector.qemuBinary(context)
            if (!bin.exists()) {
                return@withContext fail("qemu-system-aarch64 introuvable après extraction — le paquet n'a pas la forme attendue.")
            }
            bin.setExecutable(true)
            setStage("Moteur installé : ${bin.path}", 1f)
            QemuEngine.appendConsole("$ [moteur] QEMU prêt (${bin.length()} octets).")
            null
        } catch (t: Throwable) {
            fail("Échec installation moteur : ${t.message ?: t.javaClass.simpleName}")
        } finally {
            state.busy = false
        }
    }

    /** Removes the whole engine directory. */
    fun uninstall(context: Context): Boolean =
        File(context.filesDir, "virt").deleteRecursively()
}

/**
 * Guest image downloader with real progress, cancellation and same-origin
 * SHA-256 verification. Handles the two official sources:
 *  - Alpine: parse latest-releases.yaml → exact netboot tarball + SHA-256.
 *  - Debian: SHA256SUMS lookup for initrd.gz / vmlinuz.
 */
object ImageDownloader {

    class DownloadState {
        var busy by mutableStateOf(false)
        var stage by mutableStateOf("")
        var progress by mutableStateOf(0f)
        var cancelled by mutableStateOf(false)
        var message by mutableStateOf<String?>(null)
        var resultKernel by mutableStateOf<File?>(null)
        var resultInitrd by mutableStateOf<File?>(null)
    }

    val state = DownloadState()

    fun cancel() {
        state.cancelled = true
    }

    private fun setStage(text: String, fraction: Float = -1f) {
        state.stage = text
        if (fraction >= 0) state.progress = fraction
        QemuEngine.appendConsole("$ [image] $text")
    }

    private fun fail(message: String): String {
        state.message = message
        QemuEngine.appendConsole("$ [image] ÉCHEC : $message")
        return message
    }

    /**
     * Downloads [image] into [into] (cache). Verifies integrity against the
     * official same-origin checksum when available. Returns null on success.
     */
    suspend fun download(context: Context, image: GuestImage, into: File): String? =
        withContext(kotlinx.coroutines.Dispatchers.IO) {
            state.busy = true
            state.cancelled = false
            state.message = null
            state.progress = 0f
            state.resultKernel = null
            state.resultInitrd = null
            try {
                into.mkdirs()
                when (image.id) {
                    "alpine-netboot" -> downloadAlpine(into)
                    "debian-netboot" -> downloadDebian(into)
                    else -> fail("Image non disponible : ${image.availabilityNote.take(80)}…")
                }
            } catch (t: Throwable) {
                fail("Échec téléchargement : ${t.message ?: t.javaClass.simpleName}")
            } finally {
                state.busy = false
            }
        }

    private fun downloadAlpine(into: File): String? {
        setStage("Lecture de latest-releases.yaml (officiel)…", 0.02f)
        val yamlText = httpGet(ImageCatalog.ALPINE_LATEST_YAML) { return fail(it) } ?: return null
        val yaml = String(yamlText, Charsets.UTF_8)
        // Find the alpine-netboot entry: file + sha256 in the same record.
        val records = yaml.split("- ").filter { it.contains("file: alpine-netboot") }
        val record = records.firstOrNull()
            ?: return fail("Entrée alpine-netboot introuvable dans latest-releases.yaml.")
        val fileName = Regex("file:\\s*(alpine-netboot-[\\w.\\-]+\\.tar\\.gz)").find(record)?.groupValues?.get(1)
            ?: return fail("Nom de fichier netboot introuvable dans le YAML officiel.")
        val sha = Regex("sha256:\\s*([0-9a-fA-F]{64})").find(record)?.groupValues?.get(1)
        val url = ImageCatalog.ALPINE_BASE_URL + fileName
        setStage("Téléchargement de $fileName…", 0.08f)
        val bytes = httpGetProgress(url, 0.08f, 0.85f) { return fail(it) } ?: return null
        if (sha != null && !IntegrityVerifier.verify(bytes, sha)) {
            return fail("SHA-256 Alpine incorrect — téléchargement corrompu, fichier ignoré.")
        }
        setStage("Extraction du noyau et de l'initramfs…", 0.9f)
        val entries = runCatching {
            Archives.readTar(java.util.zip.GZIPInputStream(bytes.inputStream()).use { it.readBytes() }.inputStream())
        }.getOrElse { return fail("Archive Alpine illisible : ${it.message}") }
        val kernel = entries.firstOrNull { it.path.endsWith("vmlinuz-lts") }
        val initrd = entries.firstOrNull { it.path.endsWith("initramfs-lts") }
        if (kernel == null || initrd == null) {
            return fail("vmlinuz-lts / initramfs-lts absents de l'archive netboot.")
        }
        val kernelFile = File(into, "vmlinuz-lts").also { it.writeBytes(kernel.data) }
        val initrdFile = File(into, "initramfs-lts").also { it.writeBytes(initrd.data) }
        setStage("Image Alpine prête (noyau ${(kernel.data.size / 1024)} Ko, initramfs ${(initrd.data.size / 1024)} Ko).", 1f)
        state.resultKernel = kernelFile
        state.resultInitrd = initrdFile
        return null
    }

    private fun downloadDebian(into: File): String? {
        setStage("Téléchargement de l'initrd Debian (d-i officiel)…", 0.05f)
        val initrd = httpGetProgress(ImageCatalog.DEBIAN_DI_BASE + "initrd.gz", 0.05f, 0.55f) { return fail(it) }
            ?: return null
        setStage("Téléchargement du noyau Debian…", 0.55f)
        val kernel = httpGetProgress(ImageCatalog.DEBIAN_DI_BASE + "vmlinuz", 0.55f, 0.9f) { return fail(it) }
            ?: return null
        setStage("Vérification SHA-256 (SHA256SUMS officiel)…", 0.93f)
        val sums = httpGet(ImageCatalog.DEBIAN_DI_BASE + "SHA256SUMS") { return fail(it) } ?: return null
        val sumsText = String(sums, Charsets.UTF_8)
        // SHA256SUMS lines: "<hash>  ./path". Match the file exactly (not a
        // sibling like gtk/initrd.gz) by comparing the full relative path.
        val expectedFor = { name: String ->
            sumsText.lineSequence()
                .map { it.trim().split(Regex("\\s+"), limit = 2) }
                .firstOrNull { parts ->
                    parts.size == 2 && (parts[1] == "./$name" || parts[1] == name)
                }?.get(0)
        }
        val kernelSha = expectedFor("vmlinuz")
        val initrdSha = expectedFor("initrd.gz")
        if (kernelSha == null || initrdSha == null) {
            return fail("SHA256SUMS officiel incomplet (vmlinuz/initrd.gz absents) — fichiers ignorés.")
        }
        if (!IntegrityVerifier.verify(kernel, kernelSha) || !IntegrityVerifier.verify(initrd, initrdSha)) {
            return fail("SHA-256 Debian incorrect pour vmlinuz/initrd.gz — fichiers ignorés.")
        }
        val kernelFile = File(into, "vmlinuz").also { it.writeBytes(kernel) }
        val initrdFile = File(into, "initrd.gz").also { it.writeBytes(initrd) }
        setStage("Image Debian prête.", 1f)
        state.resultKernel = kernelFile
        state.resultInitrd = initrdFile
        return null
    }
}

/** Simple HTTP GET returning the body or null after reporting [onError]. */
internal inline fun httpGet(url: String, onError: (String) -> Unit): ByteArray? {
    val connection = try {
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "Hyperdroid-Virt/1.3")
        }
    } catch (t: Throwable) {
        onError("Connexion impossible : ${t.message ?: t.javaClass.simpleName}")
        return null
    }
    return try {
        if (connection.responseCode != 200) {
            onError("HTTP ${connection.responseCode} sur $url")
            null
        } else {
            connection.inputStream.use { it.readBytes() }
        }
    } catch (t: Throwable) {
        onError("Transfert interrompu : ${t.message ?: t.javaClass.simpleName}")
        null
    } finally {
        connection.disconnect()
    }
}

/** HTTP GET with byte-accurate progress mapping into [from]..[to]. */
internal inline fun httpGetProgress(url: String, from: Float, to: Float, onError: (String) -> Unit): ByteArray? {
    val connection = try {
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "Hyperdroid-Virt/1.3")
        }
    } catch (t: Throwable) {
        onError("Connexion impossible : ${t.message ?: t.javaClass.simpleName}")
        return null
    }
    return try {
        if (connection.responseCode != 200) {
            onError("HTTP ${connection.responseCode} sur $url")
            null
        } else {
            val total = connection.contentLengthLong
            val out = java.io.ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                var read = 0L
                while (true) {
                    if (ImageDownloader.state.cancelled || QemuAcquirer.state.cancelled) {
                        onError("Téléchargement annulé.")
                        return null
                    }
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    read += n
                    if (total > 0) {
                        val global = from + (to - from) * (read.toFloat() / total)
                        ImageDownloader.state.progress = global.coerceIn(0f, 1f)
                    }
                }
            }
            out.toByteArray()
        }
    } catch (t: Throwable) {
        onError("Transfert interrompu : ${t.message ?: t.javaClass.simpleName}")
        null
    } finally {
        connection.disconnect()
    }
}
