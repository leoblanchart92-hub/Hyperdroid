package com.hyperdroid.sim

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

enum class BootStage { BOOTING, RUNNING, LOCKED }

enum class SimRunState(val label: String) {
    STOPPED("Arrêté"),
    RUNNING("En cours d'exécution"),
    SUSPENDED("Suspendu"),
}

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
 * A simulated environment instance. Every user-visible state (boot progress,
 * toggles, notes, files, recents, lock state) lives here. All persistent
 * state (settings + notes) is written to SharedPreferences when the
 * environment is suspended, so the Kotlin object can be fully released from
 * memory and rebuilt on the next start.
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
    var panelOpen by mutableStateOf(false)
    var hostMenuOpen by mutableStateOf(false)
    var firstBootToastDone by mutableStateOf(false)
    var useNavBar by mutableStateOf(spec.navMode == SimNavMode.NAV_BAR)
    var drawerOpen by mutableStateOf(false)
    var lockOpen by mutableStateOf(false)
    var clockStyleOverride by mutableStateOf(spec.clockStyle)
    var themeHueShift by mutableStateOf(0f)
    val calcHistory = mutableStateListOf<String>()
    val notifCategories = mutableMapOf("system" to true, "apps" to true, "media" to true)

    val notifications = mutableStateListOf<String>()
    val recentApps = mutableStateListOf<String>()
    val notes = mutableStateListOf<SimNote>()
    val files = mutableListOf<SimFileEntry>()

    private val notePrefsKey = "sim_notes_${spec.osId}"
    private val settingsPrefsKey = "sim_settings_${spec.osId}"

    init {
        notifications.addAll(spec.notificationFlavor)
        files.addAll(seedFiles())
        notes.addAll(loadPersistedNotes())
        restoreSettings()
        loadCalcHistory()
        loadNotifCategories()
    }

    fun finishBoot() {
        if (bootStage == BootStage.BOOTING) {
            bootStage = BootStage.LOCKED
            lockOpen = true
        }
    }

    val navModeEffective: SimNavMode
        get() = if (useNavBar) SimNavMode.NAV_BAR else SimNavMode.GESTURES

    fun unlock() {
        lockOpen = false
        bootStage = BootStage.RUNNING
    }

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
        drawerOpen = false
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

    // ------------------------------------------------------ calculator history

    fun pushCalcHistory(line: String) {
        calcHistory.add(0, line)
        if (calcHistory.size > 20) calcHistory.removeAt(calcHistory.lastIndex)
        prefs.edit().putString("sim_calc_${spec.osId}", calcHistory.joinToString("\u0001")).apply()
    }

    fun clearCalcHistory() {
        calcHistory.clear()
        prefs.edit().putString("sim_calc_${spec.osId}", "").apply()
    }

    private fun loadCalcHistory() {
        prefs.getString("sim_calc_${spec.osId}", null)?.takeIf { it.isNotBlank() }?.let {
            calcHistory.addAll(it.split("\u0001"))
        }
    }

    // -------------------------------------------------- notification categories

    fun setNotifCategory(key: String, enabled: Boolean) {
        notifCategories[key] = enabled
        prefs.edit().putString("sim_notif_${spec.osId}", notifCategories.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
    }

    private fun loadNotifCategories() {
        prefs.getString("sim_notif_${spec.osId}", null)?.let { raw ->
            raw.split(",").forEach { pair ->
                val parts = pair.split(":")
                if (parts.size == 2) notifCategories[parts[0]] = parts[1] == "true"
            }
        }
    }

    // ------------------------------------------------------------- sim files

    fun removeFile(name: String) {
        files.removeAll { it.name == name }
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

    // ------------------------------------------------- settings persistence

    /** Writes the whole environment configuration so this instance can be freed. */
    fun persistSettings() {
        val e = prefs.edit()
            .putInt("${settingsPrefsKey}_wall", wallpaperIndex)
            .putBoolean("${settingsPrefsKey}_dark", darkMode)
            .putBoolean("${settingsPrefsKey}_wifi", wifiEnabled)
            .putBoolean("${settingsPrefsKey}_bt", bluetoothEnabled)
            .putBoolean("${settingsPrefsKey}_plane", airplaneMode)
            .putBoolean("${settingsPrefsKey}_torch", torchEnabled)
            .putBoolean("${settingsPrefsKey}_rot", rotationLock)
            .putBoolean("${settingsPrefsKey}_dnd", dndEnabled)
            .putBoolean("${settingsPrefsKey}_hotspot", hotspotEnabled)
            .putBoolean("${settingsPrefsKey}_bsave", batterySaver)
            .putFloat("${settingsPrefsKey}_bright", brightness)
            .putFloat("${settingsPrefsKey}_vol", volume)
            .putInt("${settingsPrefsKey}_battery", batteryLevel)
            .putBoolean("${settingsPrefsKey}_navbar", useNavBar)
            .putBoolean("${settingsPrefsKey}_toast", firstBootToastDone)
            .putFloat("${settingsPrefsKey}_hue", themeHueShift)
            .putString("${settingsPrefsKey}_recents", recentApps.joinToString(","))
        e.apply()
    }

    private fun restoreSettings() {
        val key = settingsPrefsKey
        if (prefs.contains("${key}_wall")) {
            wallpaperIndex = prefs.getInt("${key}_wall", 0)
            darkMode = prefs.getBoolean("${key}_dark", true)
            wifiEnabled = prefs.getBoolean("${key}_wifi", true)
            bluetoothEnabled = prefs.getBoolean("${key}_bt", false)
            airplaneMode = prefs.getBoolean("${key}_plane", false)
            torchEnabled = prefs.getBoolean("${key}_torch", false)
            rotationLock = prefs.getBoolean("${key}_rot", false)
            dndEnabled = prefs.getBoolean("${key}_dnd", false)
            hotspotEnabled = prefs.getBoolean("${key}_hotspot", false)
            batterySaver = prefs.getBoolean("${key}_bsave", false)
            brightness = prefs.getFloat("${key}_bright", 0.72f)
            volume = prefs.getFloat("${key}_vol", 0.6f)
            batteryLevel = prefs.getInt("${key}_battery", batteryLevel)
            useNavBar = prefs.getBoolean("${key}_navbar", spec.navMode == SimNavMode.NAV_BAR)
            firstBootToastDone = prefs.getBoolean("${key}_toast", false)
            themeHueShift = prefs.getFloat("${key}_hue", 0f)
            recentApps.clear()
            prefs.getString("${key}_recents", null)?.takeIf { it.isNotBlank() }?.let {
                recentApps.addAll(it.split(",").filter { id -> id.isNotBlank() })
            }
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
 * Registry of simulated environments with a real lifecycle.
 *
 * - At most ONE environment is active at a time (memory safety by default).
 * - Suspending an environment persists its state, removes the Kotlin instance
 *   and frees its memory; re-entering rebuilds it and restores the state.
 * - Resource usage is estimated and surfaced to the perf dashboard.
 */
object SimEngine {

    private const val RUNNING_BUDGET_MB = 22 // documented estimate per environment

    private val instances = mutableMapOf<String, SimInstance>()

    /** osId -> persisted run state, shown in the simulator manager. */
    private val runStates = mutableMapOf<String, SimRunState>()

    var activeEnvironmentId by mutableStateOf<String?>(null)
        private set

    fun instanceFor(spec: SimSpec, appContext: Context): SimInstance =
        instances.getOrPut(spec.osId) {
            val prefs = appContext.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
            runStates[spec.osId] = SimRunState.RUNNING
            activeEnvironmentId = spec.osId
            SimInstance(spec, prefs)
        }

    /**
     * Suspends the environment: state persisted, instance removed from the
     * heap, memory freed. The next start restores the saved configuration.
     */
    fun suspendEnvironment(context: Context, osId: String) {
        val prefs = context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
        instances[osId]?.persistSettings()
        instances.remove(osId)
        if (activeEnvironmentId == osId) activeEnvironmentId = null
        runStates[osId] = SimRunState.SUSPENDED
        prefs.edit().putString("run_state_$osId", SimRunState.SUSPENDED.name).apply()
    }

    fun stopEnvironment(context: Context, osId: String) {
        val prefs = context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
        instances[osId]?.persistSettings()
        instances.remove(osId)
        if (activeEnvironmentId == osId) activeEnvironmentId = null
        runStates[osId] = SimRunState.STOPPED
        prefs.edit().putString("run_state_$osId", SimRunState.STOPPED.name).apply()
    }

    fun restartEnvironment(context: Context, osId: String) {
        instances[osId]?.let { instance ->
            instance.persistSettings()
            instance.bootStage = BootStage.BOOTING
            instance.bootLineIndex = 0
            instance.activeAppId = null
            instance.panelOpen = false
            instance.drawerOpen = false
            instance.lockOpen = false
            runStates[osId] = SimRunState.RUNNING
            activeEnvironmentId = osId
        }
    }

    /** Never allows two memory-heavy simulations at once. */
    fun ensureOnlyActive(context: Context, osId: String) {
        val others = instances.keys.filter { it != osId }
        others.forEach { suspendEnvironment(context, it) }
    }

    fun stateOf(osId: String): SimRunState? {
        if (instances.containsKey(osId) && activeEnvironmentId == osId) return SimRunState.RUNNING
        return runStates[osId]
    }

    fun loadPersistedStates(context: Context): Map<String, SimRunState> {
        val prefs = context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
        val result = mutableMapOf<String, SimRunState>()
        prefs.all.keys.filter { it.startsWith("run_state_") }.forEach { key ->
            val osId = key.removePrefix("run_state_")
            runCatching { SimRunState.valueOf(prefs.getString(key, null) ?: return@forEach) }
                .getOrNull()?.let { result[osId] = it }
        }
        runStates.clear()
        runStates.putAll(result)
        return result
    }

    /** Estimated MB for ALL resident environments — honest formula, not a measurement. */
    fun estimatedMemoryMb(): Int =
        instances.size * RUNNING_BUDGET_MB + 4

    fun runningEnvironmentCount(): Int = instances.size

    /** Environment boot duration helper used by the boot screen. */
    suspend fun releaseAllForTesting(context: Context) {
        instances.clear()
        activeEnvironmentId = null
    }

    fun wipeSimulatedData(context: Context) {
        instances.clear()
        activeEnvironmentId = null
        runStates.clear()
        context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE).edit().clear().apply()
    }
}
