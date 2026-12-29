package com.hyperdroid.virt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the REAL virtualization engine's pure logic. These verify
 * code, not hardware: a green CI run proves the pipeline logic, NOT that a
 * VM boots on a physical phone — that distinction is stated everywhere.
 */
class VirtEngineTest {

    private fun config(disk: String? = null) = VmConfig(
        id = "t", name = "Test", imageId = "alpine-netboot",
        ramMb = 512, vcpus = 2, diskMb = 0,
        kernelPath = "/k/vmlinuz", initrdPath = "/k/initrd", diskPath = disk,
        createdAtMs = 0L,
    )

    // ------------------------------------------------------------ QEMU args

    @Test
    fun `qemu args use direct kernel boot on virt machine`() {
        val args = QemuArgsBuilder.buildArgs("/q/bin/qemu-system-aarch64", config(), useKvm = false)
        assertTrue(args.contains("-M")); assertTrue(args.contains("virt"))
        assertTrue(args.contains("-cpu")); assertTrue(args.contains("cortex-a57"))
        assertTrue(args.contains("-smp")); assertTrue(args.contains("2"))
        assertTrue(args.contains("-m")); assertTrue(args.contains("512"))
        assertTrue(args.contains("-nographic"))
        assertTrue(args.contains("-kernel")); assertTrue(args.contains("/k/vmlinuz"))
        assertTrue(args.contains("-initrd")); assertTrue(args.contains("/k/initrd"))
        assertTrue(args.contains("-append")); assertTrue(args.contains("console=ttyAMA0"))
        assertFalse("TCG boot must not pass -enable-kvm", args.contains("-enable-kvm"))
        assertEquals("/q/bin/qemu-system-aarch64", args.first())
    }

    @Test
    fun `kvm backend switches cpu to host and enables kvm`() {
        val args = QemuArgsBuilder.buildArgs("/q/bin/qemu-system-aarch64", config(), useKvm = true)
        assertTrue(args.contains("-enable-kvm"))
        assertTrue(args.contains("host"))
    }

    @Test
    fun `tcg multithread flag emits real accel argument`() {
        val off = QemuArgsBuilder.buildArgs(
            "/q/bin/qemu-system-aarch64", config(), useKvm = false,
            options = VirtLaunchOptions(tcgMultiThread = false),
        )
        val on = QemuArgsBuilder.buildArgs(
            "/q/bin/qemu-system-aarch64", config(), useKvm = false,
            options = VirtLaunchOptions(tcgMultiThread = true),
        )
        assertTrue(!off.contains("tcg,thread=multi"))
        assertTrue(on.contains("-accel"))
        assertTrue(on.contains("tcg,thread=multi"))
    }

    @Test
    fun `guest networking flag switches nic from none to user`() {
        val off = QemuArgsBuilder.buildArgs("/q/bin", config(), useKvm = false, options = VirtLaunchOptions())
        val on = QemuArgsBuilder.buildArgs("/q/bin", config(), useKvm = false, options = VirtLaunchOptions(userNetworking = true))
        val nicOff = off[off.indexOf("-nic") + 1]
        val nicOn = on[on.indexOf("-nic") + 1]
        assertEquals("none", nicOff)
        assertEquals("user", nicOn)
    }

    @Test
    fun `vnc display flag replaces nographic with vnc server args`() {
        val args = QemuArgsBuilder.buildArgs(
            "/q/bin", config(), useKvm = false,
            options = VirtLaunchOptions(vncDisplay = true),
        )
        assertTrue(!args.contains("-nographic"))
        assertTrue(args.contains("-display")); assertTrue(args.contains("none"))
        assertTrue(args.contains("-serial")); assertTrue(args.contains("stdio"))
        assertTrue(args.contains("-vnc")); assertTrue(args.contains("127.0.0.1:1"))
    }

    @Test
    fun `virtio gpu device is added only with vnc display`() {
        val withVnc = QemuArgsBuilder.buildArgs(
            "/q/bin", config(), useKvm = false,
            options = VirtLaunchOptions(vncDisplay = true, virtioGpu = true),
        )
        assertTrue(withVnc.contains("virtio-gpu-pci"))
        val withoutVnc = QemuArgsBuilder.buildArgs(
            "/q/bin", config(), useKvm = false,
            options = VirtLaunchOptions(vncDisplay = false, virtioGpu = true),
        )
        assertTrue(!withoutVnc.contains("virtio-gpu-pci"))
    }

    @Test
    fun `bios path switches to uefi boot without direct kernel artifacts`() {
        val args = QemuArgsBuilder.buildArgs(
            "/q/bin", config(), useKvm = false,
            options = VirtLaunchOptions(biosPath = "/fw/QEMU_EFI.fd"),
        )
        assertTrue(args.contains("-bios")); assertTrue(args.contains("/fw/QEMU_EFI.fd"))
        assertTrue(!args.contains("-kernel"))
        assertTrue(!args.contains("-initrd"))
        assertTrue(!args.contains("-append"))
        assertTrue(args.contains("-nic"))
    }

    @Test
    fun `disk adds virtio block device`() {
        val args = QemuArgsBuilder.buildArgs("/q/bin/qemu", config(disk = "/k/disk.img"), useKvm = false)
        assertTrue(args.contains("-drive"))
        val drive = args[args.indexOf("-drive") + 1]
        assertTrue(drive.contains("file=/k/disk.img"))
        assertTrue(drive.contains("format=raw"))
        assertTrue(args.contains("-device"))
        assertEquals("virtio-blk-device,drive=hd0", args[args.indexOf("-device") + 1])
    }

    @Test
    fun `ram and vcpus stay within bounds`() {
        assertEquals(256 to 1, VmConfig.sanitize(64, 0))
        assertEquals(2048 to 4, VmConfig.sanitize(8192, 16))
        assertEquals(1024 to 2, VmConfig.sanitize(1024, 2))
    }

    // ------------------------------------------------------ backend priority

    @Test
    fun `kvm picked only when device is readable`() {
        val report = BackendClassifier.classify(
            kvmPresent = true, kvmReadable = true, hypervisorProp = null,
            avfServiceVisible = null, qemuInstalled = true,
        )
        assertEquals(BackendType.KVM, report.primary)
    }

    @Test
    fun `present but unreadable kvm falls back to qemu`() {
        val report = BackendClassifier.classify(
            kvmPresent = true, kvmReadable = false, hypervisorProp = null,
            avfServiceVisible = null, qemuInstalled = true,
        )
        assertEquals(BackendType.QEMU_TCG, report.primary)
        assertTrue(report.explanation.contains("root"))
    }

    @Test
    fun `no backend is explicit incompatibility`() {
        val report = BackendClassifier.classify(
            kvmPresent = false, kvmReadable = false, hypervisorProp = null,
            avfServiceVisible = false, qemuInstalled = false,
        )
        assertEquals(BackendType.NONE, report.primary)
    }

    @Test
    fun `avf hypervisor prop is reported but never selected`() {
        val report = BackendClassifier.classify(
            kvmPresent = false, kvmReadable = false, hypervisorProp = "1",
            avfServiceVisible = true, qemuInstalled = false,
        )
        assertEquals(BackendType.NONE, report.primary)
        assertTrue(report.explanation.contains("application tierce"))
    }

    // -------------------------------------------------------- resource guard

    @Test
    fun `vm with ample headroom starts`() {
        val mb = 1024L * 1024L
        val decision = VmResourceGuard.canStart(availableBytes = 2_000 * mb, requestedRamMb = 512, alreadyRunningVmRamMb = 0)
        assertTrue(decision.allowed)
    }

    @Test
    fun `vm without headroom is refused with explanation`() {
        val mb = 1024L * 1024L
        val decision = VmResourceGuard.canStart(availableBytes = 500 * mb, requestedRamMb = 512, alreadyRunningVmRamMb = 0)
        assertFalse(decision.allowed)
        assertNotNull(decision.reason)
    }

    @Test
    fun `suspended vm memory counts back`() {
        val mb = 1024L * 1024L
        val refused = VmResourceGuard.canStart(availableBytes = 900 * mb, requestedRamMb = 512, alreadyRunningVmRamMb = 0)
        val allowed = VmResourceGuard.canStart(availableBytes = 900 * mb, requestedRamMb = 512, alreadyRunningVmRamMb = 512)
        assertFalse(refused.allowed)
        assertTrue(allowed.allowed)
    }

    // ------------------------------------------------------------- signals

    @Test
    fun `suspend and resume use real process signals`() {
        assertEquals("kill -19 42", VmSignals.suspendCommand(42))
        assertEquals("kill -18 42", VmSignals.resumeCommand(42))
        assertTrue(VmSignals.isSuspendSignal("kill -19 42"))
        assertTrue(VmSignals.isResumeSignal("kill -18 42"))
    }

    // --------------------------------------------------------- integrity

    @Test
    fun `sha256 of known vector matches`() {
        // SHA-256("abc")
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            IntegrityVerifier.sha256Hex("abc".toByteArray()),
        )
    }

    @Test
    fun `integrity check accepts only exact hash`() {
        val hash = IntegrityVerifier.sha256Hex("payload".toByteArray())
        assertTrue(IntegrityVerifier.verify("payload".toByteArray(), hash.uppercase()))
        assertFalse(IntegrityVerifier.verify("payload!".toByteArray(), hash))
    }

    // ------------------------------------------------------ image honesty

    @Test
    fun `only official free images are downloadable`() {
        val available = ImageCatalog.all.filter { it.available }
        assertTrue("At least one real image must exist", available.isNotEmpty())
        available.forEach {
            assertNotNull(it.downloadUrl)
            assertTrue(it.downloadSizeMb > 0)
            assertTrue(it.arch == "aarch64")
        }
        // Every vendor Android entry must be honestly unavailable.
        val vendor = ImageCatalog.all.filter { it.osName !in listOf("Alpine Linux", "Debian GNU/Linux") }
        vendor.forEach {
            assertFalse("${it.displayName} must not claim availability", it.available)
            assertTrue(it.downloadUrl == null)
        }
    }

    @Test
    fun `vendor android images never boot with any backend`() {
        ImageCatalog.all.filter { !it.available }.forEach { image ->
            BackendType.entries.forEach { backend ->
                assertFalse(image.bootsWithBackend(backend))
            }
        }
    }
}
