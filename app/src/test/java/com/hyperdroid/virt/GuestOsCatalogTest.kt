package com.hyperdroid.virt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Honesty tests for the v1.5.0 real-install catalogue: the machine-readable
 * verdicts must match the actual technical investigation. A regression here
 * would mean the UI offers downloads the engine cannot boot.
 */
class GuestOsCatalogTest {

    @Test
    fun `exactly alpine and debian are installable`() {
        val installable = GuestOsCatalog.installable.map { it.id }
        assertEquals(listOf("alpine-netboot", "debian-netboot"), installable)
    }

    @Test
    fun `all eleven requested systems are covered`() {
        val ids = GuestOsCatalog.all.map { it.id }
        listOf(
            "android-aosp-emulator", "android-cuttlefish", "lineageos", "pixel",
            "magicos", "honor_os", "hyperos", "one_ui", "coloros", "oxygenos",
            "nothing_os", "windows_phone",
        ).forEach { id -> assertTrue("missing candidate $id", ids.contains(id)) }
    }

    @Test
    fun `impossible candidates never expose a download url`() {
        GuestOsCatalog.all.filter { it.verdict == InstallVerdict.IMPOSSIBLE }.forEach {
            assertNull("${it.id} must not offer a download", it.officialUrl)
            assertTrue("${it.id} must explain the blocker", !it.blocker.isNullOrBlank())
        }
    }

    @Test
    fun `installable candidates have official https provenance and checksums`() {
        GuestOsCatalog.installable.forEach {
            assertTrue("${it.id} url must be https", it.officialUrl!!.startsWith("https://"))
            assertNotNull("${it.id} must declare a checksum source", it.checksumSource)
            assertTrue(it.ramNeededMb >= 256)
            assertTrue(it.downloadSizeMb > 0)
            assertTrue(it.engineRequirement.contains("QEMU"))
        }
    }

    @Test
    fun `android emulator blocker cites goldfish precisely`() {
        val aosp = GuestOsCatalog.byId("android-aosp-emulator")!!
        assertTrue(aosp.blocker!!.contains("goldfish"))
        assertTrue(aosp.blocker!!.contains("ranchu"))
    }

    @Test
    fun `proprietary systems are never installable`() {
        val proprietary = listOf("magicos", "honor_os", "hyperos", "one_ui", "coloros", "oxygenos", "nothing_os", "windows_phone", "pixel")
        proprietary.forEach { id ->
            assertEquals("$id must be IMPOSSIBLE", InstallVerdict.IMPOSSIBLE, GuestOsCatalog.byId(id)!!.verdict)
        }
    }

    @Test
    fun `byte formatting is human readable`() {
        assertEquals("512 o", InstallManager.formatBytes(512L))
        assertEquals("1,0 Ko".replace(",", "."), InstallManager.formatBytes(1024L).replace(",", "."))
        assertTrue(InstallManager.formatBytes(5 * 1024L * 1024L).endsWith("Mo"))
    }
}
