package com.hyperdroid.perf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the launch preflight decision logic — the code that decides
 * whether a simulated environment may start. These run on the JVM in CI
 * (testReleaseUnitTest), giving real verified evidence for the v1.2.0 RAM
 * fix. Runtime behaviour on physical hardware is documented separately.
 */
class LaunchPreflightTest {

    private val mb = 1024L * 1024L

    @Test
    fun `ample memory allows launch without degradation`() {
        val decision = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 3_000 * mb,          // 3 GB free, healthy device
            reclaimableCacheBytes = 0,
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.HIGH_FIDELITY, // 150 MB cost
        )
        assertTrue(decision.allowed)
        assertNull(decision.degradedTo)
        assertNull(decision.notice)
    }

    @Test
    fun `tight memory degrades to ultra lite instead of blocking`() {
        val decision = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 300 * mb,            // 300 MB free
            reclaimableCacheBytes = 0,
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.HIGH_FIDELITY, // 150 MB < headroom
        )
        assertTrue("300 MB free must still launch in Ultra Lite", decision.allowed)
        assertEquals(PerformanceProfile.ULTRA_LITE, decision.degradedTo)
        assertNotNull(decision.notice)
    }

    @Test
    fun `ultra lite itself must launch in tight memory`() {
        val decision = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 300 * mb,
            reclaimableCacheBytes = 0,
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.ULTRA_LITE, // 25 MB cost
        )
        assertTrue(decision.allowed)
        assertNull(decision.degradedTo)
    }

    @Test
    fun `genuinely impossible memory blocks with explanation`() {
        val decision = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 200 * mb,            // 200 MB: even Ultra Lite fails
            reclaimableCacheBytes = 0,
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.ULTRA_LITE,
        )
        assertFalse(decision.allowed)
        assertNotNull(decision.notice)
        assertTrue(decision.notice!!.contains("Ultra Lite"))
    }

    @Test
    fun `suspending resident environments returns memory to the pool`() {
        val blocked = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 150 * mb,
            reclaimableCacheBytes = 0,
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.ULTRA_LITE,
        )
        val withResidents = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 150 * mb,
            reclaimableCacheBytes = 0,
            residentEnvironments = 3,             // 3 × 22 MB credited back
            requestedProfile = PerformanceProfile.ULTRA_LITE,
        )
        assertFalse(blocked.allowed)
        assertTrue(withResidents.allowed)
    }

    @Test
    fun `own caches reduce allocation cost`() {
        val decision = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 320 * mb,
            reclaimableCacheBytes = 100 * 1024 * 1024, // 100 MB gallery cache
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.HIGH_FIDELITY, // 150 - 75 = 75 effective
        )
        assertTrue(decision.allowed)
        assertNull(decision.degradedTo)
    }

    @Test
    fun `cache is never counted as extra system ram`() {
        // 100 MB available + 100 MB of our cache: if the cache were wrongly
        // added to availability, Ultra Lite would wrongly pass here.
        val decision = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 100 * mb,
            reclaimableCacheBytes = 100 * 1024 * 1024,
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.ULTRA_LITE,
        )
        assertFalse("App cache must not inflate system availability", decision.allowed)
    }

    @Test
    fun `catalogue ram requirement is checked against total ram`() {
        // 8 GB total with 300 MB available: the catalogue's 3 GB TOTAL class
        // requirement passes — availability is the preflight's job, not a gate.
        val decision = LaunchPreflight.decide(
            totalRamGb = 8f,
            availableBytes = 300 * mb,
            reclaimableCacheBytes = 0,
            residentEnvironments = 0,
            requestedProfile = PerformanceProfile.LITE,
        )
        assertTrue(decision.allowed)
    }

    @Test
    fun `per-profile costs stay ordered and bounded`() {
        val costs = PerformanceProfile.entries.map { LaunchPreflight.incrementalCostMb(it) }
        assertEquals(costs, costs.sorted())
        assertTrue(costs.first() in 15..40)
        assertTrue(costs.last() <= 200)
    }

    @Test
    fun `ultra lite quality is the most minimal`() {
        val ultra = PerfQuality.forProfile(PerformanceProfile.ULTRA_LITE)
        val high = PerfQuality.forProfile(PerformanceProfile.HIGH_FIDELITY)
        assertEquals(1, ultra.wallpaperLayers)
        assertEquals(64, ultra.imageDecodePx)
        assertFalse(ultra.richBootAnimation)
        assertFalse(ultra.screenTransitions)
        assertTrue(high.wallpaperLayers > ultra.wallpaperLayers)
        assertTrue(high.imageDecodePx > ultra.imageDecodePx)
    }
}
