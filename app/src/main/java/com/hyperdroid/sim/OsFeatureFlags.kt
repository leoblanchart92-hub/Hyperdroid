package com.hyperdroid.sim

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight

/**
 * Per-system feature flags (v1.7.0). Every flag maps DIRECTLY to a [SimSpec]
 * field consumed by the real simulation renderer (wallpaper, home, chrome,
 * boot) — so each flag genuinely changes the environment AND its live card
 * preview. Nothing here is cosmetic: see [applyTo].
 *
 * All fields are overrides: `null` (or empty list) keeps the OS identity
 * default defined in [SimSpecs]. Persistence is per-system SharedPreferences,
 * surviving app restarts.
 */
data class OsFlags(
    // Animations
    val transitionStyle: SimTransitionStyle? = null,
    // Apparence
    val wallKind: SimWallKind? = null,
    val iconShape: SimIconShape? = null,
    val boldStatus: Boolean? = null,
    // Navigation
    val navMode: SimNavMode? = null,
    val drawerStyle: SimDrawerStyle? = null,
    // Applications
    val gridColumns: Int? = null,
    val showSearchPill: Boolean? = null,
    // Widgets
    val largeClock: Boolean? = null,
    val clockStyle: SimClockStyle? = null,
    // Notifications
    val flavorNotifications: Boolean? = null,
) {
    val hasOverrides: Boolean
        get() = transitionStyle != null || wallKind != null || iconShape != null ||
            boldStatus != null || navMode != null || drawerStyle != null ||
            gridColumns != null || showSearchPill != null || largeClock != null ||
            clockStyle != null || flavorNotifications != null

    /**
     * Applies this override set onto a base spec. Pure and unit-tested:
     * overridden fields change, every other field keeps the OS identity.
     */
    fun applyTo(base: SimSpec): SimSpec = base.copy(
        transitionStyle = transitionStyle ?: base.transitionStyle,
        wallKind = wallKind ?: base.wallKind,
        iconShape = iconShape ?: base.iconShape,
        statusWeight = if (boldStatus == true) FontWeight.Bold
        else if (boldStatus == false) FontWeight.Normal
        else base.statusWeight,
        navMode = navMode ?: base.navMode,
        drawerStyle = drawerStyle ?: base.drawerStyle,
        gridColumns = gridColumns ?: base.gridColumns,
        searchPillLabel = if (showSearchPill == false) "" else base.searchPillLabel,
        largeClock = largeClock ?: base.largeClock,
        clockStyle = clockStyle ?: base.clockStyle,
        notificationFlavor = if (flavorNotifications == false) emptyList() else base.notificationFlavor,
    )
}

/**
 * Store + loader for per-system flags. [revision] is bumped on every save so
 * previews recompose through `remember(revision)` at call sites.
 */
object OsFeatureFlags {

    var revision by mutableStateOf(0)
        private set

    private var prefs: android.content.SharedPreferences? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences("os_feature_flags", Context.MODE_PRIVATE)
    }

    fun load(osId: String): OsFlags {
        val p = prefs ?: return OsFlags()
        val key = { name: String -> "${osId}_$name" }
        return OsFlags(
            transitionStyle = p.getString(key("transition"), null)?.let { runCatching { SimTransitionStyle.valueOf(it) }.getOrNull() },
            wallKind = p.getString(key("wall"), null)?.let { runCatching { SimWallKind.valueOf(it) }.getOrNull() },
            iconShape = p.getString(key("icon"), null)?.let { runCatching { SimIconShape.valueOf(it) }.getOrNull() },
            boldStatus = if (p.contains(key("boldStatus"))) p.getBoolean(key("boldStatus"), false) else null,
            navMode = p.getString(key("nav"), null)?.let { runCatching { SimNavMode.valueOf(it) }.getOrNull() },
            drawerStyle = p.getString(key("drawer"), null)?.let { runCatching { SimDrawerStyle.valueOf(it) }.getOrNull() },
            gridColumns = if (p.contains(key("columns"))) p.getInt(key("columns"), 4) else null,
            showSearchPill = if (p.contains(key("searchPill"))) p.getBoolean(key("searchPill"), true) else null,
            largeClock = if (p.contains(key("largeClock"))) p.getBoolean(key("largeClock"), true) else null,
            clockStyle = p.getString(key("clock"), null)?.let { runCatching { SimClockStyle.valueOf(it) }.getOrNull() },
            flavorNotifications = if (p.contains(key("flavorNotif"))) p.getBoolean(key("flavorNotif"), true) else null,
        )
    }

    fun save(osId: String, flags: OsFlags) {
        val p = prefs ?: return
        val e = p.edit()
        val key = { name: String -> "${osId}_$name" }
        with(e) {
            if (flags.transitionStyle != null) putString(key("transition"), flags.transitionStyle!!.name) else remove(key("transition"))
            if (flags.wallKind != null) putString(key("wall"), flags.wallKind!!.name) else remove(key("wall"))
            if (flags.iconShape != null) putString(key("icon"), flags.iconShape!!.name) else remove(key("icon"))
            if (flags.boldStatus != null) putBoolean(key("boldStatus"), flags.boldStatus!!) else remove(key("boldStatus"))
            if (flags.navMode != null) putString(key("nav"), flags.navMode!!.name) else remove(key("nav"))
            if (flags.drawerStyle != null) putString(key("drawer"), flags.drawerStyle!!.name) else remove(key("drawer"))
            if (flags.gridColumns != null) putInt(key("columns"), flags.gridColumns!!) else remove(key("columns"))
            if (flags.showSearchPill != null) putBoolean(key("searchPill"), flags.showSearchPill!!) else remove(key("searchPill"))
            if (flags.largeClock != null) putBoolean(key("largeClock"), flags.largeClock!!) else remove(key("largeClock"))
            if (flags.clockStyle != null) putString(key("clock"), flags.clockStyle!!.name) else remove(key("clock"))
            if (flags.flavorNotifications != null) putBoolean(key("flavorNotif"), flags.flavorNotifications!!) else remove(key("flavorNotif"))
            apply()
        }
        revision++
    }

    fun reset(osId: String) = save(osId, OsFlags())
}
