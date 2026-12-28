package com.hyperdroid.perf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Performance profiles. These values REALLY change the simulator:
 * boot animation complexity, wallpaper layer count, image decode size,
 * transition style. Nothing here is decorative advertising.
 */
enum class PerformanceProfile(val label: String, val description: String) {
    ULTRA_LITE(
        "Ultra Lite",
        "Rendu minimal mais soigné : un seul calque de fond, boot statique, images 64 px, aucune transition. Conçu pour démarrer même quand la mémoire libre est très faible.",
    ),
    LITE(
        "Lite",
        "Animations simplifiées, fonds d'écran allégés, images décodées en basse résolution. Idéal si la mémoire disponible est faible.",
    ),
    BALANCED(
        "Équilibré",
        "Animations et qualité d'image standard. Bon compromis entre fidélité visuelle et consommation.",
    ),
    HIGH_FIDELITY(
    "Haute fidélité",
        "Animations avancées, effets d'éclairage supplémentaires, images haute résolution. Utilise plus de mémoire.",
    ),
}

/** Effective quality knobs actually consumed by the renderer. */
data class PerfQuality(
    val profile: PerformanceProfile,
    val autoAdjusted: Boolean,
    /** Extra wallpaper layers drawn (mesh blobs / aurora bands). */
    val wallpaperLayers: Int,
    /** Max side in px used when decoding gallery images. */
    val imageDecodePx: Int,
    /** Boot animation style: false = static logo + progress only. */
    val richBootAnimation: Boolean,
    /** True = slide/fade transitions between screens. */
    val screenTransitions: Boolean,
    /** Subtle glow effects on cards and pills. */
    val glowEffects: Boolean,
) {
    companion object {
        fun forProfile(profile: PerformanceProfile, autoAdjusted: Boolean = false) = when (profile) {
            PerformanceProfile.ULTRA_LITE -> PerfQuality(profile, autoAdjusted, wallpaperLayers = 1, imageDecodePx = 64, richBootAnimation = false, screenTransitions = false, glowEffects = false)
            PerformanceProfile.LITE -> PerfQuality(profile, autoAdjusted, wallpaperLayers = 2, imageDecodePx = 96, richBootAnimation = false, screenTransitions = false, glowEffects = false)
            PerformanceProfile.BALANCED -> PerfQuality(profile, autoAdjusted, wallpaperLayers = 3, imageDecodePx = 160, richBootAnimation = true, screenTransitions = true, glowEffects = false)
            PerformanceProfile.HIGH_FIDELITY -> PerfQuality(profile, autoAdjusted, wallpaperLayers = 4, imageDecodePx = 256, richBootAnimation = true, screenTransitions = true, glowEffects = true)
        }
    }
}

/**
 * One memory measurement of the host. All values come from real Android
 * APIs — nothing is invented. Hyperdroid cannot reserve or control system
 * RAM; it can only observe and adapt.
 */
data class MemorySnapshot(
    val totalGb: Float,
    val availableGb: Float,
    /** Raw availability in bytes, straight from ActivityManager.MemoryInfo. */
    val availableBytes: Long,
    val availableFraction: Float,
    val systemLowMemory: Boolean,
    val hyperdroidPssMb: Int,
    val simulatorEstimatedMb: Int,
    val timestampMs: Long,
) {
    val pressure: MemoryPressure
        get() = when {
            systemLowMemory || availableFraction < 0.15f -> MemoryPressure.CRITICAL
            availableFraction < 0.25f -> MemoryPressure.HIGH
            availableFraction < 0.40f -> MemoryPressure.MODERATE
            else -> MemoryPressure.NORMAL
        }

    val availableFractionPercent: Int get() = (availableFraction * 100).toInt()
}

enum class MemoryPressure(val label: String) {
    NORMAL("Normale"),
    MODERATE("Modérée"),
    HIGH("Élevée — optimisations appliquées"),
    CRITICAL("Critique — effets réduits au maximum"),
}

/** Selection of profile mode: fixed profile or AUTO adaptation. */
sealed class PerfMode {
    data class Fixed(val profile: PerformanceProfile) : PerfMode()
    data object Auto : PerfMode()
}
