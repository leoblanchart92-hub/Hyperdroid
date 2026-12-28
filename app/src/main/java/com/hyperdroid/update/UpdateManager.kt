package com.hyperdroid.update

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hyperdroid.update.UpdateManager.VersionStatus
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class UpdateStatus { IDLE, CHECKING, AVAILABLE, UP_TO_DATE, CHECK_FAILED, DOWNLOADING, DOWNLOADED, DOWNLOAD_FAILED, INSTALLING }

data class LatestRelease(
    val tag: String,
    val name: String,
    val changelog: String,
    val apkUrl: String,
    val apkName: String,
    val apkSizeBytes: Long,
)

/**
 * Reactive state consumed by the Paramètres screen.
 */
class UpdateState {
    var status by mutableStateOf(UpdateStatus.IDLE)
    var release by mutableStateOf<LatestRelease?>(null)
    var progress by mutableStateOf(0f)
    var downloadedFile by mutableStateOf<File?>(null)
    var error by mutableStateOf<String?>(null)

    fun resetError() {
        error = null
    }
}

/**
 * Automatic application update system backed by GitHub Releases.
 *
 * - Detects newer versions via the public GitHub API (no credentials).
 * - Displays the changelog of the newer release.
 * - Downloads the APK with real progress reporting.
 * - Opens the Android package installer (user data is preserved: a package
 *   update never touches its data directory, and the signing identity is
 *   stable across releases — see keystore/README.md).
 */
object UpdateManager {

    const val REPO = "leoblanchart92-hub/Hyperdroid"
    const val RELEASES_PAGE = "https://github.com/$REPO/releases"

    fun currentVersion(context: Context): String = try {
        val pm = context.packageManager
        pm.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (t: Throwable) {
        "?"
    }

    /** Returns true when [latestTag] is strictly newer than [currentTag]. */
    fun isNewer(currentTag: String, latestTag: String): Boolean {
        val current = parse(currentTag)
        val latest = parse(latestTag)
        if (latest == null || current == null) return false
        for (i in 0 until maxOf(current.size, latest.size)) {
            val a = current.getOrNull(i) ?: 0
            val b = latest.getOrNull(i) ?: 0
            if (a != b) return b > a
        }
        return false
    }

    private fun parse(tag: String): List<Int>? {
        val digits = tag.removePrefix("v").removePrefix("V").takeWhile { it.isDigit() || it == '.' }
        val parts = digits.split('.').map { it.toIntOrNull() ?: return null }
        return parts.ifEmpty { null }
    }

    suspend fun checkForUpdate(context: Context, state: UpdateState) {
        state.status = UpdateStatus.CHECKING
        state.resetError()
        try {
            val release = fetchLatestRelease()
            if (release == null) {
                state.status = UpdateStatus.CHECK_FAILED
                state.error = "Impossible de contacter GitHub Releases."
                return
            }
            state.release = release
            state.status = if (isNewer("v" + currentVersion(context), release.tag)) {
                UpdateStatus.AVAILABLE
            } else {
                UpdateStatus.UP_TO_DATE
            }
        } catch (t: Throwable) {
            state.status = UpdateStatus.CHECK_FAILED
            state.error = "Vérification impossible : ${t.message ?: "erreur réseau"}"
        }
    }

    suspend fun downloadAndInstall(context: Context, state: UpdateState) {
        val release = state.release
        if (release == null) {
            state.status = UpdateStatus.DOWNLOAD_FAILED
            state.error = "Aucune version à télécharger."
            return
        }
        state.status = UpdateStatus.DOWNLOADING
        state.progress = 0f
        state.resetError()
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, release.apkName.ifBlank { "hyperdroid-update.apk" })
            download(release.apkUrl, target) { fraction -> state.progress = fraction }
            state.downloadedFile = target
            state.status = UpdateStatus.DOWNLOADED
        } catch (t: Throwable) {
            state.status = UpdateStatus.DOWNLOAD_FAILED
            state.error = "Téléchargement interrompu : ${t.message ?: "erreur réseau"}"
        }
    }

    /** Hands the downloaded APK to the Android package installer. */
    fun openInstaller(context: Context, state: UpdateState) {
        val file = state.downloadedFile ?: return
        state.status = UpdateStatus.INSTALLING
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context, "com.hyperdroid.fileprovider", file,
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
            state.status = UpdateStatus.DOWNLOADED
            state.error = "Installation impossible : ${t.message}"
        }
    }

    // -------------------------------------------------------------- network

    private fun fetchLatestRelease(): LatestRelease? {
        val connection = try {
            val url = URL("https://api.github.com/repos/$REPO/releases/latest")
            (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Hyperdroid-App")
            }
        } catch (t: Throwable) {
            return null
        }
        return try {
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseReleaseJson(body)
        } catch (t: Throwable) {
            null
        } finally {
            connection.disconnect()
        }
    }

    /** Minimal JSON extraction — no serializer dependency needed. */
    internal fun parseReleaseJson(json: String): LatestRelease? {
        val tag = extractString(json, "tag_name") ?: return null
        val name = extractString(json, "name") ?: tag
        val body = extractString(json, "body") ?: ""
        val assetRegex = Regex("\"name\"\\s*:\\s*\"([^\"]+\\.apk)\".*?\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"", RegexOption.DOT_MATCHES_ALL)
        val sizeRegex = Regex("\"size\"\\s*:\\s*(\\d+)")
        val assetMatch = assetRegex.find(json) ?: return null
        val apkName = assetMatch.groupValues[1]
        val apkUrl = assetMatch.groupValues[2]
        val apkSize = sizeRegex.find(assetMatch.value)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        return LatestRelease(
            tag = tag,
            name = name,
            changelog = body.replace("\\r\\n", "\n").replace("\\n", "\n").replace("\\\"", "\""),
            apkUrl = apkUrl,
            apkName = apkName,
            apkSizeBytes = apkSize,
        )
    }

    private fun extractString(json: String, key: String): String? {
        val regex = Regex("\"$key\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        return regex.find(json)?.groupValues?.get(1)
    }

    private fun download(url: String, target: File, onProgress: (Float) -> Unit) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "Hyperdroid-App")
        }
        try {
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        read += n
                        if (total > 0) onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                    }
                    output.flush()
                }
            }
            if (total > 0 && target.length() != total.toLong()) {
                throw IllegalStateException("Taille inattendue du fichier téléchargé")
            }
        } finally {
            connection.disconnect()
        }
    }
}
