package com.hyperdroid.perf

import android.content.Context
import com.hyperdroid.sim.SimBitmapCache
import com.hyperdroid.sim.SimEngine

/**
 * Result of the launch preflight for one simulated environment.
 */
data class LaunchDecision(
    val allowed: Boolean,
    /** Non-null when the launch must run under a lighter profile. */
    val degradedTo: PerformanceProfile?,
    /** User-visible explanation (also used for the blocked dialog). */
    val notice: String?,
)

/**
 * Intelligent memory preflight before starting an environment.
 *
 * The decision logic is PURE and unit-tested (see app/src/test). It uses:
 *  - a FRESH sample of system available memory at launch time (not the stale
 *    startup snapshot),
 *  - a documented per-profile incremental cost model for the environment we
 *    are about to add,
 *  - our own reclaimable caches (which reduce what we will allocate — they
 *    are NOT counted as extra system RAM: clearing an app cache does not
 *    magically increase device memory),
 *  - the memory returned by suspending resident environments before launch.
 *
 * The process PSS is never subtracted from system RAM: these are different
 * accounting spaces. Hyperdroid never force-stops other applications and
 * never controls Android's memory manager.
 */
object LaunchPreflight {

    /**
     * Documented incremental cost of rendering ONE environment, per profile.
     * These are estimates (clearly labeled as such in the UI), derived from
     * the profile's layer count, decode sizes and animation load.
     */
    fun incrementalCostMb(profile: PerformanceProfile): Int = when (profile) {
        PerformanceProfile.ULTRA_LITE -> 25
        PerformanceProfile.LITE -> 45
        PerformanceProfile.BALANCED -> 80
        PerformanceProfile.HIGH_FIDELITY -> 150
    }

    /**
     * Headroom Android itself should keep. We never plan to consume memory
     * beyond this floor — this protects the host system, it is NOT a way to
     * "reserve" RAM.
     */
    const val MIN_HEADROOM_MB = 180

    /** Suspending a resident environment returns roughly this much to us. */
    private const val RESIDENT_ENV_MB = 22

    /**
     * Pure decision function.
     *
     * @param availableBytes fresh ActivityManager availability BEFORE launch.
     * @param reclaimableCacheBytes bytes held by OUR caches (e.g. gallery
     *   bitmaps) that we release before allocating the environment.
     * @param residentEnvironments environments currently in memory that will
     *   be suspended before this launch.
     */
    fun decide(
        totalRamGb: Float,
        availableBytes: Long,
        reclaimableCacheBytes: Int,
        residentEnvironments: Int,
        requestedProfile: PerformanceProfile,
    ): LaunchDecision {
        val availableMb = (availableBytes / (1024L * 1024L)).toInt() +
            residentEnvironments * RESIDENT_ENV_MB

        // Our freed caches reduce the NEW allocation, not the system pool.
        fun effectiveCostMb(profile: PerformanceProfile): Int {
            val cacheMb = reclaimableCacheBytes / (1024 * 1024)
            val gross = incrementalCostMb(profile)
            return (gross - minOf(cacheMb, gross / 2)).coerceAtLeast(15)
        }

        val requestedCost = effectiveCostMb(requestedProfile)
        if (availableMb - requestedCost >= MIN_HEADROOM_MB) {
            return LaunchDecision(allowed = true, degradedTo = null, notice = null)
        }

        // Memory is tight: try the lightest profile before refusing.
        val ultraCost = effectiveCostMb(PerformanceProfile.ULTRA_LITE)
        if (availableMb - ultraCost >= MIN_HEADROOM_MB) {
            return LaunchDecision(
                allowed = true,
                degradedTo = PerformanceProfile.ULTRA_LITE,
                notice = "Mémoire libre limitée (${availableMb} Mo). Lancement en Ultra Lite pour garantir le démarrage.",
            )
        }

        return LaunchDecision(
            allowed = false,
            degradedTo = null,
            notice = "Démarrage impossible en sécurité : ${availableMb} Mo libres, " +
                "${ultraCost + MIN_HEADROOM_MB} Mo nécessaires même en Ultra Lite. " +
                "Fermez des applications ou redémarrez le téléphone, puis réessayez.",
        )
    }

    /**
     * Full preflight against the live device: fresh memory sample, cache
     * release, decision, and profile forcing when a degradation is required.
     */
    fun preflight(context: Context, requestedProfile: PerformanceProfile): LaunchDecision {
        // Fresh numbers, not the startup snapshot.
        PerfController.sampleMemory(
            context,
            activeEnvironmentCount = SimEngine.runningEnvironmentCount(),
            cachedBitmapBytes = SimBitmapCache.currentBytes(),
        )
        val snap = PerfController.snapshot
            ?: return LaunchDecision(true, null, null) // cannot measure → never invent a block

        PerfController.clearForcedProfile()
        val decision = decide(
            totalRamGb = snap.totalGb,
            availableBytes = snap.availableBytes,
            reclaimableCacheBytes = SimBitmapCache.currentBytes(),
            residentEnvironments = SimEngine.runningEnvironmentCount(),
            requestedProfile = requestedProfile,
        )
        if (decision.degradedTo != null) {
            SimBitmapCache.clear()
            PerfController.forceProfileOnce(decision.degradedTo)
            PerfController.publishNotice(decision.notice)
        }
        return decision
    }
}
