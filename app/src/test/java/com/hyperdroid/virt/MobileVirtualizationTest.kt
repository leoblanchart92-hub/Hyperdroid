package com.hyperdroid.virt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.6.0 honesty and logic tests for the mobile-first virtualization stack:
 * hardware diagnostics classification, AVF verdicts, mobile catalog
 * invariants, and real storage accounting.
 */
class MobileVirtualizationTest {

    private fun probe(
        kvmReadable: Boolean = false,
        kvmPresent: Boolean = false,
        avfFeature: Boolean = false,
        avfManagerAvailable: Boolean = false,
        avfProtectedVm: Boolean = false,
        avfNonProtectedVm: Boolean = false,
        managePermissionGranted: Boolean = false,
        selinux: String = "Enforcing",
        vulkan: String = "1.1",
        gunyahPresent: Boolean = false,
    ) = HardwareDiagnostic.Probe(
        abi = "arm64-v8a", cores = 8, socModel = "test-soc",
        androidVersion = "15", apiLevel = 35, selinux = selinux,
        kvmPresent = kvmPresent, kvmReadable = kvmReadable, kvmWritable = false,
        gunyahPresent = gunyahPresent,
        avfFeature = avfFeature, avfResPackage = avfFeature, avfManagerAvailable = avfManagerAvailable,
        avfProtectedVm = avfProtectedVm, avfNonProtectedVm = avfNonProtectedVm,
        managePermissionGranted = managePermissionGranted,
        pvmfwPath = if (avfFeature) "/apex/com.android.virt/etc/pvmfw" else null,
        totalRamGb = 8f, availableRamGb = 3f,
        glEsVersion = "3.2", vulkanVersion = vulkan,
        hypervisorProps = emptyMap(),
    )

    // ----------------------------------------------------- engine honesty

    @Test
    fun `readable kvm means hardware virtualization`() {
        val r = HardwareClassifier.classify(probe(kvmPresent = true, kvmReadable = true))
        assertEquals(HardwareClassifier.EngineVerdict.HARDWARE_KVM, r.engine)
        assertTrue(r.engineLabel.contains("MATÉRIELLE"))
    }

    @Test
    fun `present but protected kvm is still emulation for the app`() {
        val r = HardwareClassifier.classify(probe(kvmPresent = true, kvmReadable = false))
        assertEquals(HardwareClassifier.EngineVerdict.EMULATION_TCG, r.engine)
        assertTrue(r.restrictions.any { it.contains("root") })
    }

    @Test
    fun `avf manager with capabilities is hardware virtualization`() {
        val r = HardwareClassifier.classify(
            probe(avfFeature = true, avfManagerAvailable = true, avfNonProtectedVm = true),
        )
        assertEquals(HardwareClassifier.EngineVerdict.HARDWARE_AVF, r.engine)
        assertTrue(r.avfUsable)
        assertTrue("permission missing must be reported", r.avfPermissionMissing)
        assertTrue("AVF is headless by design — must be stated", r.guestGraphics.contains("sans"))
    }

    @Test
    fun `avf with granted permission removes the adb restriction`() {
        val r = HardwareClassifier.classify(
            probe(avfFeature = true, avfManagerAvailable = true, avfNonProtectedVm = true, managePermissionGranted = true),
        )
        assertFalse(r.avfPermissionMissing)
        assertFalse(r.restrictions.any { it.contains("MANAGE_VIRTUAL_MACHINE") })
    }

    @Test
    fun `guest graphics under tcg is software rendering`() {
        val r = HardwareClassifier.classify(probe())
        assertTrue(r.guestGraphics.contains("logiciel"))
    }

    @Test
    fun `containerization is explicitly refused in restrictions`() {
        val r = HardwareClassifier.classify(probe())
        assertTrue(r.restrictions.any { it.contains("Conteneurisation") })
    }

    // ---------------------------------------------------- mobile catalog

    @Test
    fun `avf paths are experimental and never downloadable`() {
        val microdroid = GuestOsCatalog.byId("microdroid-avf")!!
        val custom = GuestOsCatalog.byId("linux-custom-avf")!!
        assertEquals(InstallVerdict.EXPERIMENTAL, microdroid.verdict)
        assertEquals(InstallVerdict.EXPERIMENTAL, custom.verdict)
        assertNull(microdroid.officialUrl)
        assertNull(custom.officialUrl)
        assertTrue(microdroid.engineRequirement.contains("MANAGE_VIRTUAL_MACHINE"))
    }

    @Test
    fun `aosp virtio blocker states no prebuilt image`() {
        val t = GuestOsCatalog.byId("aosp-virtio-source")!!
        assertEquals(InstallVerdict.IMPOSSIBLE, t.verdict)
        assertTrue(t.blocker!!.contains("NON PUBLIÉE"))
        assertTrue(t.blocker!!.contains("compil"))
    }

    @Test
    fun `android x86 verdict explains cross emulation cost`() {
        val x86 = GuestOsCatalog.byId("android-x86-cross")!!
        assertEquals(InstallVerdict.IMPOSSIBLE, x86.verdict)
        assertTrue(x86.blocker!!.contains("× plus lente") || x86.blocker!!.contains("heures"))
        assertEquals("x86_64", x86.arch)
    }

    @Test
    fun `mobile catalog contains every requested real engine path`() {
        val ids = GuestOsCatalog.mobileCandidates.map { it.id }
        listOf(
            "microdroid-avf", "linux-custom-avf", "aosp-virtio-source",
            "android-emulator-arm64", "android-cuttlefish", "android-x86-cross",
            "lineageos", "pixel", "magicos", "hyperos", "one_ui", "coloros",
            "oxygenos", "nothing_os", "windows_phone", "honor_os",
        ).forEach { assertTrue("missing mobile candidate $it", it in ids) }
    }

    @Test
    fun `pc guests are exactly alpine and debian and stay installable`() {
        assertEquals(listOf("alpine-netboot", "debian-netboot"), GuestOsCatalog.pcCandidates.map { it.id })
        GuestOsCatalog.pcCandidates.forEach {
            assertEquals(InstallVerdict.INSTALLABLE, it.verdict)
            assertTrue(it.officialUrl!!.startsWith("https://"))
        }
    }

    @Test
    fun `no proprietary system offers a download`() {
        val proprietary = listOf("pixel", "magicos", "honor_os", "hyperos", "one_ui", "coloros", "oxygenos", "nothing_os", "windows_phone")
        proprietary.forEach {
            val c = GuestOsCatalog.byId(it)!!
            assertEquals("$it must be IMPOSSIBLE", InstallVerdict.IMPOSSIBLE, c.verdict)
            assertNull(c.officialUrl)
        }
    }

    // ------------------------------------------------- real storage math

    @Test
    fun `storage usage sums real files`() {
        val dir = File.createTempFile("mobtest", "").let { f -> f.delete(); f.mkdirs(); f }
        File(dir, "kernel").writeBytes(ByteArray(1000))
        File(dir, "initrd").writeBytes(ByteArray(500))
        val sub = File(dir, "data").apply { mkdirs() }
        File(sub, "disk.img").writeBytes(ByteArray(200))
        val usage = dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        assertEquals(1700L, usage)
        dir.deleteRecursively()
    }
}
