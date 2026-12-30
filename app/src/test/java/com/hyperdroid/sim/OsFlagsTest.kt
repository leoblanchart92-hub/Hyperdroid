package com.hyperdroid.sim

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.7.0 per-system feature flags: every flag must map to a REAL SimSpec
 * field consumed by the renderer, and overrides must never leak into
 * unrelated fields.
 */
class OsFlagsTest {

    private val base = SimSpecs.forOs("magicos")

    @Test
    fun `empty flags keep the full os identity`() {
        val applied = OsFlags().applyTo(base)
        assertEquals(base, applied)
        assertFalse(OsFlags().hasOverrides)
    }

    @Test
    fun `transition override changes only transition style`() {
        val applied = OsFlags(transitionStyle = SimTransitionStyle.ZOOM).applyTo(base)
        assertEquals(SimTransitionStyle.ZOOM, applied.transitionStyle)
        assertEquals(base.wallKind, applied.wallKind)
        assertEquals(base.navMode, applied.navMode)
        assertEquals(base.gridColumns, applied.gridColumns)
        assertEquals(base.clockStyle, applied.clockStyle)
    }

    @Test
    fun `appearance flags apply to wallpaper icons and status weight`() {
        val applied = OsFlags(
            wallKind = SimWallKind.AURORA,
            iconShape = SimIconShape.CIRCLE,
            boldStatus = true,
        ).applyTo(base)
        assertEquals(SimWallKind.AURORA, applied.wallKind)
        assertEquals(SimIconShape.CIRCLE, applied.iconShape)
        assertEquals(FontWeight.Bold, applied.statusWeight)
        assertEquals(base.transitionStyle, applied.transitionStyle)
    }

    @Test
    fun `search pill flag hides the pill through an empty label`() {
        val hidden = OsFlags(showSearchPill = false).applyTo(base)
        assertEquals("", hidden.searchPillLabel)
        val shown = OsFlags(showSearchPill = true).applyTo(base)
        assertEquals(base.searchPillLabel, shown.searchPillLabel)
    }

    @Test
    fun `notification flag empties the real flavor list`() {
        assertTrue(base.notificationFlavor.isNotEmpty())
        val applied = OsFlags(flavorNotifications = false).applyTo(base)
        assertTrue(applied.notificationFlavor.isEmpty())
    }

    @Test
    fun `grid columns are real pagination inputs`() {
        val applied = OsFlags(gridColumns = 6).applyTo(base)
        assertEquals(6, applied.gridColumns)
    }

    @Test
    fun `live spec equals base when nothing is persisted`() {
        // No OsFeatureFlags.init in JVM tests → load() returns empty flags.
        assertEquals(SimSpecs.forOs("magicos"), SimSpecs.forOsLive("magicos"))
    }

    @Test
    fun `every requested catalogue system has a distinct live identity`() {
        val ids = listOf("magicos", "honor_os", "hyperos", "one_ui", "coloros", "oxygenos", "nothing_os", "pixel", "lineage", "windows_phone")
        val identities = ids.map { SimSpecs.forOsLive(it) }
        // each spec is unique across systems (name + accent + wallpaper base)
        assertEquals(ids.size, identities.map { it.systemName to it.wallBase }.toSet().size)
    }
}
