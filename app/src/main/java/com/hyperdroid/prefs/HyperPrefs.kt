package com.hyperdroid.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class AccentTheme(
    val name: String,
    val primary: Color,
    val secondary: Color,
) {
    val gradient: Brush get() = Brush.linearGradient(listOf(primary, secondary))
}

/**
 * Hyperdroid application preferences (host app, not the simulator).
 * Backed by SharedPreferences so they survive restarts.
 */
object HyperPrefs {

    val accents = listOf(
        AccentTheme("Violet nébuleuse", Color(0xFF8B7CFF), Color(0xFF56D9E8)),
        AccentTheme("Cyan turbo", Color(0xFF38C6D9), Color(0xFF4EE0B3)),
        AccentTheme("Solar flare", Color(0xFFFF8A5C), Color(0xFFFF5FA2)),
    )

    var accentIndex by mutableStateOf(0)
        private set
    var reducedAnimations by mutableStateOf(false)
        private set
    var autoCheckUpdates by mutableStateOf(true)
        private set

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.getSharedPreferences("hyperdroid_prefs", Context.MODE_PRIVATE)
        accentIndex = prefs!!.getInt("accent", 0).coerceIn(0, accents.lastIndex)
        reducedAnimations = prefs!!.getBoolean("reduced_anim", false)
        autoCheckUpdates = prefs!!.getBoolean("auto_check", true)
    }

    val accent: AccentTheme get() = accents[accentIndex]

    fun setAccent(index: Int) {
        accentIndex = index.coerceIn(0, accents.lastIndex)
        prefs?.edit()?.putInt("accent", accentIndex)?.apply()
    }

    fun updateReducedAnimations(value: Boolean) {
        reducedAnimations = value
        prefs?.edit()?.putBoolean("reduced_anim", value)?.apply()
    }

    fun updateAutoCheckUpdates(value: Boolean) {
        autoCheckUpdates = value
        prefs?.edit()?.putBoolean("auto_check", value)?.apply()
    }
}
