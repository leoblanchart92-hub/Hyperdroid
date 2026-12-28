package com.hyperdroid.device

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.util.DisplayMetrics
import com.hyperdroid.virt.VirtualizationProbe
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Automatic host-device detection. Runs once at startup on a worker
 * dispatcher; no manual configuration is required.
 *
 * Every read is defensive: a missing property or unavailable service must
 * never crash the app, it only degrades the dashboard.
 */
object DeviceInspector {

    fun inspect(context: Context): DeviceProfile {
        val manufacturer = (Build.MANUFACTURER ?: "inconnu").trim()
        val brand = (Build.BRAND ?: manufacturer).trim()
        val model = (Build.MODEL ?: "Modèle inconnu").trim()

        val totalRamGb = readTotalRamGb(context)
        val (storageTotal, storageFree) = readStorageGb()
        val battery = readBatteryPercent(context)
        val virtualization = VirtualizationProbe.probe(totalRamGb, storageFree)

        val distro = detectDistribution(manufacturer, brand)
        val osVersion = detectOsVersion(distro, manufacturer)

        return DeviceProfile(
            manufacturer = manufacturer.replaceFirstChar { it.uppercase(Locale.getDefault()) },
            brand = brand,
            model = model,
            deviceCode = Build.DEVICE ?: Build.PRODUCT ?: "?",
            buildFingerprint = Build.FINGERPRINT ?: "?",
            distribution = distro,
            osVersion = osVersion,
            androidVersion = Build.VERSION.RELEASE ?: "?",
            apiLevel = Build.VERSION.SDK_INT,
            socModel = detectSoc(),
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "?",
            coreCount = Runtime.getRuntime().availableProcessors(),
            totalRamGb = totalRamGb,
            availableRamGb = readAvailableRamGb(context),
            totalStorageGb = storageTotal,
            availableStorageGb = storageFree,
            batteryPercent = battery,
            kernelVersion = System.getProperty("os.version") ?: "?",
            screenDensityBucket = densityBucket(context),
            rootHint = detectRootHint(),
            virtualization = virtualization,
        )
    }

    // ---------------------------------------------------------------- distro

    fun detectDistribution(manufacturer: String, brand: String): OsDistribution {
        val man = manufacturer.lowercase(Locale.ROOT)
        val br = brand.lowercase(Locale.ROOT)

        // Property-based detection first: it works even when manufacturers
        // ship cross-branded firmware.
        if (prop("ro.build.version.magic") != null) return OsDistribution.MAGICOS
        if (prop("ro.mi.os.version.name") != null || prop("ro.miui.ui.version.name") != null) {
            return OsDistribution.HYPEROS
        }
        if (prop("ro.build.version.emui") != null) return OsDistribution.EMUI
        if (prop("ro.oxygen.version") != null || prop("ro.build.version.ota")?.startsWith("Oxygen") == true) {
            return OsDistribution.OXYGENOS
        }
        if (prop("ro.build.version.oplusrom") != null || prop("ro.oplus.version") != null) {
            return OsDistribution.COLOROS
        }
        val fp = (Build.FINGERPRINT ?: "").lowercase(Locale.ROOT)
        if (fp.contains("lineage")) return OsDistribution.LINEAGE
        if (fp.contains("e_os") || fp.contains("elineageos") || fp.contains("/e/")) return OsDistribution.EOS

        return when {
            man.contains("honor") -> OsDistribution.HONOR_OS
            man.contains("huawei") -> OsDistribution.EMUI
            man.contains("xiaomi") || man.contains("redmi") || man.contains("poco") -> OsDistribution.HYPEROS
            man.contains("samsung") -> OsDistribution.ONE_UI
            man.contains("oneplus") -> OsDistribution.OXYGENOS
            man.contains("oppo") -> OsDistribution.COLOROS
            man.contains("realme") -> OsDistribution.COLOROS
            man.contains("google") -> OsDistribution.PIXEL_ANDROID
            man.contains("motorola") || man.contains("moto") -> OsDistribution.HELLO_UI
            man.contains("fairphone") || man.contains("teracube") -> OsDistribution.AOSP
            br.contains("lineage") -> OsDistribution.LINEAGE
            else -> OsDistribution.AOSP
        }
    }

    private fun detectOsVersion(distro: OsDistribution, manufacturer: String): String = when (distro) {
        OsDistribution.MAGICOS -> prop("ro.build.version.magic")?.let { "MagicOS $it" }
        OsDistribution.HONOR_OS -> prop("ro.build.version.magic")?.let { "HONOR OS $it" }
        OsDistribution.EMUI -> prop("ro.build.version.emui")?.let {
            "EMUI " + it.removePrefix("EmotionUI_").removePrefix("EMUI_").substringBefore(".0.0") + ".0"
        }
        OsDistribution.HYPEROS -> prop("ro.mi.os.version.name") ?: prop("ro.miui.ui.version.name")?.let { "HyperOS $it" }
        OsDistribution.ONE_UI -> prop("ro.build.version.oneui")?.let { code ->
            if (code.length >= 3) "One UI ${code[0]}.${code.substring(1, 3).trimStart('0')}" else "One UI $code"
        }
        OsDistribution.OXYGENOS -> prop("ro.oxygen.version")?.let { "OxygenOS $it" }
        OsDistribution.COLOROS -> prop("ro.build.version.oplusrom")?.let { "ColorOS $it" }
        else -> null
    } ?: distro.displayName + " (" + manufacturer.replaceFirstChar { it.uppercase(Locale.getDefault()) } + ")"

    // ------------------------------------------------------------ properties

    /**
     * Reads a hidden Android system property through reflection.
     * Hidden-API enforcement tolerates SystemProperties.get, but the call is
     * still guarded: any failure returns null and detection falls back.
     */
    fun prop(key: String): String? = try {
        val clazz = Class.forName("android.os.SystemProperties")
        val getter = clazz.getMethod("get", String::class.java)
        val value = getter.invoke(null, key) as? String
        value?.takeIf { it.isNotBlank() }
    } catch (t: Throwable) {
        null
    }

    // -------------------------------------------------------------- hardware

    private fun detectSoc(): String {
        if (Build.VERSION.SDK_INT >= 31) {
            val soc = Build.SOC_MODEL
            if (!soc.isNullOrBlank() && soc != "unknown") {
                val vendor = Build.SOC_MANUFACTURER
                return if (!vendor.isNullOrBlank() && vendor != "unknown") "$soc ($vendor)" else soc
            }
        }
        val prop = prop("ro.soc.model") ?: prop("ro.board.platform") ?: prop("ro.hardware")
        return prop ?: "Non exposé par Android"
    }

    private fun readTotalRamGb(context: Context): Float {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0f
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return bytesToGb(info.totalMem)
    }

    private fun readAvailableRamGb(context: Context): Float {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0f
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return bytesToGb(info.availMem)
    }

    private fun readStorageGb(): Pair<Float, Float> {
        val stat = try {
            android.os.StatFs(Environment.getDataDirectory().path)
        } catch (t: Throwable) {
            return 0f to 0f
        }
        val total = bytesToGb(stat.totalBytes)
        val free = bytesToGb(stat.availableBytes)
        return total to free
    }

    private fun readBatteryPercent(context: Context): Int? = try {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        if (pct in 1..100) pct else null
    } catch (t: Throwable) {
        null
    }

    private fun densityBucket(context: Context): String {
        val dm: DisplayMetrics = context.resources.displayMetrics
        val dpi = dm.densityDpi
        val bucket = when {
            dpi >= 560 -> "XXHDPI+"
            dpi >= 420 -> "XHDPI"
            dpi >= 320 -> "HDPI"
            else -> "MDPI"
        }
        return "$dpi dpi ($bucket)"
    }

    private fun detectRootHint(): Boolean {
        val paths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su",
            "/system/app/Superuser.apk", "/system/bin/magisk",
        )
        return paths.any { runCatching { File(it).exists() }.getOrDefault(false) }
    }

    private fun bytesToGb(bytes: Long): Float = (bytes / (1024f * 1024f * 1024f) * 10f).roundToInt() / 10f
}
