package com.hyperdroid.device

import androidx.compose.ui.graphics.Color
import com.hyperdroid.virt.VirtualizationProfile

/**
 * Families of mobile operating systems Hyperdroid can recognise.
 * Each one carries a display identity reused across the app and the simulator.
 */
enum class OsDistribution(
    val displayName: String,
    val maker: String,
    val tint: Color,
    val monogram: String,
) {
    MAGICOS("MagicOS", "HONOR", Color(0xFF5B8DEF), "M"),
    HONOR_OS("HONOR OS", "HONOR", Color(0xFF31C8C8), "H"),
    EMUI("EMUI", "Huawei", Color(0xFFFF9F45), "E"),
    HYPEROS("HyperOS", "Xiaomi", Color(0xFFFF7043), "X"),
    ONE_UI("One UI", "Samsung", Color(0xFF4C8BF5), "S"),
    OXYGENOS("OxygenOS", "OnePlus", Color(0xFFFF5252), "O"),
    COLOROS("ColorOS", "OPPO", Color(0xFF3DC195), "C"),
    PIXEL_ANDROID("Pixel Android", "Google", Color(0xFF66BB6A), "G"),
    HELLO_UI("Hello UI", "Motorola", Color(0xFF00C2FF), "M"),
    LINEAGE("LineageOS", "LineageOS Community", Color(0xFF67C23A), "L"),
    EOS("/e/OS", "/e/ Foundation", Color(0xFF4CAF7D), "e"),
    AOSP("Android AOSP", "AOSP", Color(0xFF64B5F6), "A"),
    NOTHING_OS("Nothing OS", "Nothing", Color(0xFFE9EAEC), "N"),
    WINDOWS_PHONE("Windows Phone", "Microsoft", Color(0xFF1E9BE9), "W"),
    OTHER("Android", "Inconnu", Color(0xFF90A4AE), "?"),
}

/**
 * Everything Hyperdroid knows about the phone it is running on.
 * Filled automatically at startup by [com.hyperdroid.device.DeviceInspector].
 */
data class DeviceProfile(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val deviceCode: String,
    val buildFingerprint: String,
    val distribution: OsDistribution,
    val osVersion: String,
    val androidVersion: String,
    val apiLevel: Int,
    val socModel: String,
    val abi: String,
    val coreCount: Int,
    val totalRamGb: Float,
    val availableRamGb: Float,
    val totalStorageGb: Float,
    val availableStorageGb: Float,
    val batteryPercent: Int?,
    val kernelVersion: String,
    val screenDensityBucket: String,
    val rootHint: Boolean,
    val virtualization: VirtualizationProfile,
)
