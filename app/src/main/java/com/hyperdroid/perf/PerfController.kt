package com.hyperdroid.perf

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Debug
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/**
 * Central performance controller.
 *
 * - Holds the user-selected mode (LITE / BALANCED / HIGH FIDELITY / AUTO).
 * - Samples real memory numbers (ActivityManager.MemoryInfo + own PSS).
 * - In AUTO mode, degrades quality when available memory drops and restores
 *   it when memory returns.
 * - Tracks the bitmap cache budget so gallery decoding stays bounded.
 *
 * Honest limits: Hyperdroid only OBSERVES system RAM. It cannot reserve RAM
 * or prevent Android from killing the process in extreme pressure; AUTO mode
 * reduces our own footprint to lower that risk.
 */
object PerfController {

    private var prefs: SharedPreferences? = null

    var mode by mutableStateOf<PerfMode>(PerfMode.Auto)
        private set

    /** Last real measurement; refreshed by [sampleMemory]. */
    var snapshot by mutableStateOf<MemorySnapshot?>(null)
        private set

    /** True right after AUTO degraded the quality because of memory pressure. */
    var autoDegraded by mutableStateOf(false)
        private set

    var autoNotice by mutableStateOf<String?>(null)
        private set

    /** Bytes currently held by the simulated gallery bitmap cache. */
    var bitmapCacheBytes by mutableStateOf(0)

    /** MB estimated for running simulated environments (documented formula). */
    var simulatorEstimatedMb by mutableStateOf(0)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.getSharedPreferences("hyperdroid_perf", Context.MODE_PRIVATE)
        val saved = prefs!!.getString("mode", "AUTO") ?: "AUTO"
        mode = if (saved == "AUTO") PerfMode.Auto else PerfMode.Fixed(savedToProfile(saved))
    }

    fun selectMode(value: PerfMode) {
        mode = value
        forcedProfile = null
        prefs?.edit()?.putString("mode", modeToSaved(value))?.apply()
        autoDegraded = false
        autoNotice = null
    }

    /**
     * One-shot profile override set by the launch preflight when memory is
     * tight. It applies to the next simulated environment and is cleared when
     * the user changes the mode or starts another launch with headroom.
     */
    var forcedProfile by mutableStateOf<PerformanceProfile?>(null)
        private set

    fun forceProfileOnce(profile: PerformanceProfile) {
        forcedProfile = profile
    }

    fun clearForcedProfile() {
        forcedProfile = null
    }

    /** Publishes a transient user-visible notice (used by the preflight). */
    fun publishNotice(text: String?) {
        autoNotice = text
    }

    private fun modeToSaved(value: PerfMode): String = when (value) {
        is PerfMode.Fixed -> value.profile.name
        PerfMode.Auto -> "AUTO"
    }

    private fun savedToProfile(saved: String): PerformanceProfile =
        runCatching { PerformanceProfile.valueOf(saved) }.getOrDefault(PerformanceProfile.BALANCED)

    /**
     * The quality actually used right now: a preflight-forced profile takes
     * precedence, then the fixed profile, then the AUTO decision based on the
     * latest memory sample.
     */
    fun effectiveQuality(): PerfQuality {
        val snap = snapshot
        forcedProfile?.let {
            return PerfQuality.forProfile(it, autoAdjusted = true)
        }
        return when (mode) {
            is PerfMode.Fixed -> PerfQuality.forProfile((mode as PerfMode.Fixed).profile)
            PerfMode.Auto -> {
                val profile = when (snap?.pressure) {
                    null, MemoryPressure.NORMAL -> PerformanceProfile.HIGH_FIDELITY
                    MemoryPressure.MODERATE -> PerformanceProfile.BALANCED
                    MemoryPressure.HIGH -> PerformanceProfile.LITE
                    MemoryPressure.CRITICAL -> PerformanceProfile.ULTRA_LITE
                }
                PerfQuality.forProfile(profile, autoAdjusted = profile != PerformanceProfile.HIGH_FIDELITY)
            }
        }
    }

    // ------------------------------------------------------------- sampling

    fun sampleMemory(context: Context, activeEnvironmentCount: Int, cachedBitmapBytes: Int) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)

        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)
        val pssMb = memInfo.totalPss

        bitmapCacheBytes = cachedBitmapBytes
        // Documented estimation: one running environment costs roughly the
        // Compose UI stack (~22 MB) + its persisted content + a share of the
        // bitmap cache. Displayed to the user as an ESTIMATE, not a measure.
        simulatorEstimatedMb = activeEnvironmentCount * 22 + cachedBitmapBytes / (1024 * 1024) + 4

        snapshot = MemorySnapshot(
            totalGb = bytesToGb(info.totalMem),
            availableGb = bytesToGb(info.availMem),
            availableBytes = info.availMem,
            availableFraction = if (info.totalMem > 0) info.availMem.toFloat() / info.totalMem else 0f,
            systemLowMemory = info.lowMemory,
            hyperdroidPssMb = pssMb,
            simulatorEstimatedMb = simulatorEstimatedMb,
            timestampMs = System.currentTimeMillis(),
        )
        val current = snapshot

        if (mode is PerfMode.Auto) {
            autoDegraded = current?.let { it.pressure == MemoryPressure.HIGH || it.pressure == MemoryPressure.CRITICAL } ?: false
            autoNotice = when (current?.pressure) {
                MemoryPressure.CRITICAL ->
                    "Mémoire disponible très faible (${snapshot?.availableFractionPercent ?: 0}%). Effets réduits au maximum, cache images vidé. Android peut fermer l'application si la pression persiste."
                MemoryPressure.HIGH ->
                    "Mémoire disponible limitée (${snapshot?.availableFractionPercent ?: 0}%). Qualité réduite automatiquement (mode Lite)."
                MemoryPressure.MODERATE ->
                    "Mémoire modérée (${snapshot?.availableFractionPercent ?: 0}%). Qualité standard appliquée."
                else -> null
            }
        }
    }

    /** Callback for Application-level onTrimMemory. */
    fun onTrimMemory(level: Int) {
        if (level >= 40 /* TRIM_MEMORY_RUNNING_CRITICAL */ || level >= 15 /* TRIM_MEMORY_UI_HIDDEN group */) {
            bitmapCacheBytes = 0
        }
    }

    private fun bytesToGb(bytes: Long): Float = (bytes / (1024f * 1024f * 1024f) * 10).roundToInt() / 10f
}
