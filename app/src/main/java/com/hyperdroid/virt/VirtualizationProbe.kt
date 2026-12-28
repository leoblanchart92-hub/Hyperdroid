package com.hyperdroid.virt

import android.os.Build
import com.hyperdroid.device.DeviceInspector.prop
import java.io.File

/**
 * Probes the host for genuine Android virtualization capability.
 *
 * Facts checked, in order of reliability:
 *  - `ro.boot.hypervisor.vm.supported` / `...protected_vm.supported`:
 *    published by the bootloader on devices that ship the Android
 *    Virtualization Framework (AVF, Android 13+).
 *  - `/dev/kvm`: readable only with elevated privileges on user builds.
 *    Its absence is NOT proof of incapability — reported as such.
 *  - Android version, CPU architecture, RAM and storage headroom.
 */
object VirtualizationProbe {

    private const val MIN_RAM_GB = 6f
    private const val MIN_STORAGE_GB = 8f

    fun probe(totalRamGb: Float, freeStorageGb: Float): VirtualizationProfile {
        val vmProp = prop("ro.boot.hypervisor.vm.supported")
        val protectedVmProp = prop("ro.boot.hypervisor.protected_vm.supported")
        val kvm = runCatching {
            File("/dev/kvm").let { it.exists() && it.canRead() }
        }.getOrDefault(false)

        val avfEra = Build.VERSION.SDK_INT >= 33
        val arm64 = Build.SUPPORTED_ABIS.firstOrNull() == "arm64-v8a"
        val ramOk = totalRamGb >= MIN_RAM_GB
        val storageOk = freeStorageGb >= MIN_STORAGE_GB

        val hypervisorExposed = vmProp == "y" || vmProp == "1" || kvm

        val level = when {
            hypervisorExposed && arm64 && avfEra && ramOk && storageOk -> VirtualizationLevel.LIKELY
            arm64 && avfEra && ramOk -> VirtualizationLevel.INDICATIVE
            else -> VirtualizationLevel.UNAVAILABLE
        }

        return VirtualizationProfile(
            level = level,
            vmProperty = vmProp,
            protectedVmProperty = protectedVmProp,
            kvmDeviceReadable = kvm,
            avfEraAndroid = avfEra,
            arm64 = arm64,
            ramSufficientGb = ramOk,
            storageSufficientGb = storageOk,
            totalRamGb = totalRamGb,
            freeStorageGb = freeStorageGb,
        )
    }
}
