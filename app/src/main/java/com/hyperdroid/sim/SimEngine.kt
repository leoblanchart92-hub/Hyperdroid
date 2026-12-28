package com.hyperdroid.sim

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

enum class BootStage { BOOTING, RUNNING }

data class SimNote(
    val id: Long,
    var title: String,
    var body: String,
    var createdAtMs: Long,
)

data class SimFileEntry(
    val name: String,
    val kind: String, // image / audio / document / archive
    val sizeLabel: String,
    val modifiedLabel: String,
    val preview: String,
)

/**
 * A running simulated environment. All user-visible state (boot progress,
 * toggles, notes, files, recents) lives here, so leaving and re-entering the
 * environment keeps its continuity. Notes are also persisted to
 * SharedPreferences so they survive the app being closed.
 */
class SimInstance(
    val spec: SimSpec,
    private val prefs: SharedPreferences,
) {
    var bootStage by mutableStateOf(BootStage.BOOTING)
    var bootLineIndex by mutableStateOf(0)
    var wallpaperIndex by mutableStateOf(0)
    var darkMode by mutableStateOf(true)
    var wifiEnabled by mutableStateOf(true)
    var bluetoothEnabled by mutableStateOf(false)
    var airplaneMode by mutableStateOf(false)
    var torchEnabled by mutableStateOf(false)
    var rotationLock by mutableStateOf(false)
    var dndEnabled by mutableStateOf(false)
    var hotspotEnabled by mutableStateOf(false)
    var batterySaver by mutableStateOf(false)
    var brightness by mutableStateOf(0.72f)
    var volume by mutableStateOf(0.6f)
    var batteryLevel by mutableStateOf(Random.nextInt(55, 97))
    var activeAppId by mutableStateOf<String?>(null)
    var panelOpen by mutableStateOf(false) // quick settings + notifications
    var hostMenuOpen by mutableStateOf(false)
    var firstBootToastDone by mutableStateOf(false)
    var useNavBar by mutableStateOf(spec.navMode == SimNavMode.NAV_BAR)

    val notifications = mutableStateListOf<String>()
    val recentApps = mutableStateListOf<String>()
    val notes = mutableStateListOf<SimNote>()
    val files = mutableListOf<SimFileEntry>()

    private val notePrefsKey = "sim_notes_${spec.osId}"

    init {
        notifications.addAll(spec.notificationFlavor)
        files.addAll(seedFiles())
        notes.addAll(loadPersistedNotes())
    }

    fun finishBoot() {
        if (bootStage == BootStage.BOOTING) bootStage = BootStage.RUNNING
    }

    val navModeEffective: SimNavMode
        get() = if (useNavBar) SimNavMode.NAV_BAR else SimNavMode.GESTURES

    fun advanceBootLine(): Boolean {
        if (bootLineIndex < spec.bootLines.lastIndex) {
            bootLineIndex++
            return true
        }
        finishBoot()
        return false
    }

    fun openApp(appId: String) {
        activeAppId = appId
        panelOpen = false
        recentApps.remove(appId)
        recentApps.add(0, appId)
        if (recentApps.size > 6) recentApps.removeAt(recentApps.lastIndex)
    }

    fun closeApp() {
        activeAppId = null
    }

    fun clearNotifications() = notifications.clear()

    fun tileEnabled(id: String): Boolean = when (id) {
        "wifi" -> wifiEnabled && !airplaneMode
        "bluetooth" -> bluetoothEnabled && !airplaneMode
        "airplane" -> airplaneMode
        "torch" -> torchEnabled
        "rotation" -> rotationLock
        "dnd" -> dndEnabled
        "hotspot" -> hotspotEnabled
        "battery" -> batterySaver
        else -> false
    }

    fun toggleTile(id: String) {
        when (id) {
            "wifi" -> wifiEnabled = !wifiEnabled
            "bluetooth" -> bluetoothEnabled = !bluetoothEnabled
            "airplane" -> {
                airplaneMode = !airplaneMode
                if (airplaneMode) {
                    wifiEnabled = false
                    bluetoothEnabled = false
                }
            }
            "torch" -> torchEnabled = !torchEnabled
            "rotation" -> rotationLock = !rotationLock
            "dnd" -> dndEnabled = !dndEnabled
            "hotspot" -> hotspotEnabled = !hotspotEnabled
            "battery" -> batterySaver = !batterySaver
        }
    }

    // ---------------------------------------------------------------- notes

    fun addNote() {
        val id = (notes.maxOfOrNull { it.id } ?: 0L) + 1L
        notes.add(0, SimNote(id, "Note $id", "", System.currentTimeMillis()))
        persistNotes()
    }

    fun updateNote(id: Long, title: String, body: String) {
        val note = notes.firstOrNull { it.id == id } ?: return
        note.title = title.ifBlank { "Note $id" }
        note.body = body
        persistNotes()
    }

    fun deleteNote(id: Long) {
        notes.removeAll { it.id == id }
        persistNotes()
    }

    private fun persistNotes() {
        val encoded = notes.joinToString("\u0001") { n ->
            "${n.id}\u0002${n.title}\u0002${n.body}\u0002${n.createdAtMs}"
        }
        prefs.edit().putString(notePrefsKey, encoded).apply()
    }

    private fun loadPersistedNotes(): List<SimNote> {
        val raw = prefs.getString(notePrefsKey, null) ?: return emptyList()
        return raw.split("\u0001").mapNotNull { chunk ->
            val parts = chunk.split("\u0002")
            if (parts.size >= 4) {
                SimNote(parts[0].toLongOrNull() ?: 1L, parts[1], parts[2], parts[3].toLongOrNull() ?: 0L)
            } else null
        }
    }

    private fun seedFiles(): List<SimFileEntry> = listOf(
        SimFileEntry(
            "Bienvenue.txt", "document", "1,2 Ko", "Aujourd'hui",
            "Bienvenue dans l'environnement ${spec.systemName}.\n\n" +
                "Cet espace est une simulation fidèle exécutée par Hyperdroid, " +
                "et non un système d'exploitation réellement installé. " +
                "Chaque application ici fonctionne au sein du simulateur.",
        ),
        SimFileEntry(
            "fond_${spec.osId}.png", "image", "3,8 Mo", "Aujourd'hui",
            "Fond d'écran du système (rendu procédural).",
        ),
        SimFileEntry(
            "sonnerie_${spec.osId}.ogg", "audio", "824 Ko", "Hier",
            "Sonnerie par défaut du système.",
        ),
        SimFileEntry(
            "sauvegarde.zip", "archive", "42,7 Mo", "Il y a 3 jours",
            "Archive de configuration du simulateur.",
        ),
    )
}

/**
 * Registry of running environments. Exactly one environment is active at a
 * time; re-entering the same OS resumes its instance.
 */
object SimEngine {

    private val instances = mutableMapOf<String, SimInstance>()

    fun instanceFor(spec: SimSpec, appContext: Context): SimInstance =
        instances.getOrPut(spec.osId) {
            val prefs = appContext.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
            SimInstance(spec, prefs)
        }

    fun wipeSimulatedData(context: Context) {
        instances.clear()
        context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE).edit().clear().apply()
    }
}
