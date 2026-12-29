package com.hyperdroid.virt

import android.content.Context
import android.os.Build
import com.hyperdroid.device.DeviceInspector.prop
import java.io.File

/**
 * Real device probes for the virtualization diagnostic page. Every result
 * comes from an actual system read — nothing is assumed. Probes that can
 * fail (hidden APIs) degrade to null instead of inventing a value.
 */
object BackendDetector {

    fun probe(context: Context, qemuBinaryPath: String?): BackendReport {
        val kvmDevice = File("/dev/kvm")
        val kvmPresent = runCatching { kvmDevice.exists() }.getOrDefault(false)
        val kvmReadable = runCatching { kvmDevice.exists() && kvmDevice.canRead() }.getOrDefault(false)
        val hypervisorProp = prop("ro.boot.hypervisor.vm.supported")
        val avfVisible = probeAvfService()

        val report = BackendClassifier.classify(
            kvmPresent = kvmPresent,
            kvmReadable = kvmReadable,
            hypervisorProp = hypervisorProp,
            avfServiceVisible = avfVisible,
            qemuInstalled = qemuBinaryPath?.let { File(it).exists() } == true,
        )
        return report.copy(qemuBinaryPath = qemuBinaryPath)
    }

    /**
     * Best-effort visibility check of the AVF system service. The ServiceManager
     * API is hidden; the call may be blocked by hidden-API enforcement — any
     * failure yields null (unknown), never a fabricated "yes".
     */
    fun probeAvfService(): Boolean? = runCatching {
        val sm = Class.forName("android.os.ServiceManager")
        val get = sm.getMethod("getService", String::class.java)
        val binder = get.invoke(null, "android.system.virtualization") as? android.os.IBinder
        when {
            binder == null -> false
            else -> true
        }
    }.getOrNull()

    fun qemuRootDir(context: Context): File = File(context.filesDir, "virt/usr")

    fun qemuBinary(context: Context): File = File(qemuRootDir(context), "bin/qemu-system-aarch64")

    fun qemuInstalled(context: Context): Boolean =
        qemuBinary(context).exists() && qemuBinary(context).canExecute()

    fun cpuSummary(): String {
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "?"
        val cores = Runtime.getRuntime().availableProcessors()
        return "$abi • $cores cœurs"
    }
}

/**
 * SHA-256 integrity verification for downloaded guest images and engine
 * packages. Expected hashes come from the SAME official origin as the file
 * (e.g. Alpine's latest-releases.yaml, Termux Packages SHA256 fields) —
 * fetched over TLS. Pure comparison logic is unit-tested.
 */
object IntegrityVerifier {

    fun sha256Hex(data: ByteArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        return digest.digest(data).joinToString("") { "%02x".format(it) }
    }

    fun matches(computedHex: String, expectedHex: String): Boolean =
        computedHex.equals(expectedHex.trim().lowercase(), ignoreCase = true)

    fun verify(data: ByteArray, expectedHex: String): Boolean =
        matches(sha256Hex(data), expectedHex)
}
