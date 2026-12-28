package com.hyperdroid.sim

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hyperdroid.catalog.OsCatalog
import com.hyperdroid.catalog.OsEntry
import org.json.JSONObject
import java.io.File

/**
 * Simulation package manager.
 *
 * Each environment is a "package" described by an embedded manifest (name,
 * version, size estimate, resource requirements). Installing a package
 * performs real byte-level I/O: the manifest is written chunk by chunk into
 * the app's private storage with progress callbacks, then recorded. Removing
 * deletes the file and the record. Updating reinstalls from the manifest
 * embedded in the current app version — simulation packages ship inside the
 * APK, they are never fetched from an external server.
 */
object SimPackageManager {

    data class PackageInfo(
        val osId: String,
        val displayName: String,
        val version: String,
        val sizeKb: Long,
        val minRamGb: Float,
        val minStorageMb: Long,
        val modes: List<String>,
    )

    data class InstallRecord(
        val version: String,
        val installedAtMs: Long,
    )

    class InstallState {
        var busy by mutableStateOf(false)
        var progress by mutableStateOf(0f)
        var message by mutableStateOf<String?>(null)
    }

    private const val DIR = "simpackages"
    private const val PREF = "hyperdroid_packages"

    private val installStates = mutableMapOf<String, InstallState>()

    fun installStateFor(osId: String): InstallState =
        installStates.getOrPut(osId) { InstallState() }

    fun manifestFor(entry: OsEntry): PackageInfo {
        val json = buildManifestJson(entry)
        val obj = JSONObject(json)
        return PackageInfo(
            osId = obj.getString("id"),
            displayName = obj.getString("name"),
            version = obj.getString("version"),
            sizeKb = obj.getLong("sizeKb"),
            minRamGb = obj.getDouble("minRamGb").toFloat(),
            minStorageMb = obj.getLong("minStorageMb"),
            modes = obj.getJSONArray("modes").let { arr -> (0 until arr.length()).map { arr.getString(it) } },
        )
    }

    fun buildManifestJson(entry: OsEntry): String {
        val modes = entry.modes.joinToString("\",\"", "\"", "\"") { it.name }
        return JSONObject().apply {
            put("id", entry.id)
            put("name", entry.displayName)
            put("version", packageVersion(entry))
            put("sizeKb", estimateSizeKb(entry))
            put("minRamGb", entry.minRamGb.toDouble())
            put("minStorageMb", 64L)
            put("modes", org.json.JSONArray(modes))
        }.toString(2)
    }

    /** Packages share the app version: updates roll with app releases. */
    fun packageVersion(entry: OsEntry): String = "1.1.0"

    private fun estimateSizeKb(entry: OsEntry): Long =
        256L + entry.features.size * 12L + entry.settingsSections.size * 8L + entry.bootLines.size * 4L

    // ------------------------------------------------------------ installed

    fun installedRecord(context: Context, osId: String): InstallRecord? {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = prefs.getString("rec_$osId", null) ?: return null
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val version = obj.optString("version") ?: return null
        val file = packageFile(context, osId)
        if (!file.exists()) return null
        return InstallRecord(version, obj.optLong("installedAt", 0L))
    }

    fun isInstalled(context: Context, osId: String): Boolean =
        installedRecord(context, osId) != null

    private fun packageFile(context: Context, osId: String): File {
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        return File(dir, "$osId.hsim")
    }

    fun allInstalledIds(context: Context): List<String> {
        val dir = File(context.filesDir, DIR)
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return prefs.all.keys.filter { it.startsWith("rec_") }
            .map { it.removePrefix("rec_") }
            .filter { File(dir, "$it.hsim").exists() }
    }

    // -------------------------------------------------------------- actions

    /**
     * Installs (or updates) a package. Writes the manifest bytes chunk by
     * chunk to private storage with real progress. Returns true on success.
     */
    fun installPackage(context: Context, entry: OsEntry, onProgress: (Float) -> Unit): Boolean {
        val state = installStateFor(entry.id)
        state.busy = true
        state.message = null
        try {
            val bytes = buildManifestJson(entry).toByteArray(Charsets.UTF_8)
            val target = packageFile(context, entry.id)
            val chunk = 64
            target.outputStream().use { out ->
                var written = 0
                while (written < bytes.size) {
                    val end = minOf(written + chunk, bytes.size)
                    out.write(bytes, written, end - written)
                    written = end
                    onProgress(written.toFloat() / bytes.size)
                }
                out.flush()
            }
            val record = JSONObject()
                .put("version", packageVersion(entry))
                .put("installedAt", System.currentTimeMillis())
            context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putString("rec_${entry.id}", record.toString()).apply()
            onProgress(1f)
            return target.length() == bytes.size.toLong()
        } catch (t: Throwable) {
            state.message = "Installation échouée : ${t.message ?: "erreur d'E/S"}"
            return false
        } finally {
            state.busy = false
        }
    }

    /** Removes the package file and record, and stops the environment. */
    fun removePackage(context: Context, osId: String): Boolean {
        SimEngine.stopEnvironment(context, osId)
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        prefs.edit().remove("rec_$osId").apply()
        return packageFile(context, osId).delete()
    }

    fun updateAvailable(context: Context, entry: OsEntry): Boolean {
        val record = installedRecord(context, entry.id) ?: return false
        return record.version != packageVersion(entry)
    }

    /** Called once when the package list should be rebuilt after app updates. */
    fun ensureDirectory(context: Context) {
        File(context.filesDir, DIR).mkdirs()
    }
}
