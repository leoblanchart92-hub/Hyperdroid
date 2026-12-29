package com.hyperdroid.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Multiverse feature flags (v1.4.0). Every flag has a REAL effect on real
 * behavior — none of them is cosmetic:
 *
 *  - experimentalAndroidGuest: reveals the experimental Android AOSP guest
 *    panel (honest requirements included). Off by default.
 *  - tcgMultiThread: QEMU `-accel tcg,thread=multi` — genuinely parallel
 *    guest CPU translation (valid for arm64 host + arm64 guest).
 *  - guestNetworkingUser: QEMU `-nic user` (slirp) instead of `-nic none` —
 *    real network access inside the guest.
 *  - guestDisplayVnc: QEMU `-vnc 127.0.0.1:1` and the in-app VNC viewer
 *    (RFB 3.8, raw encoding) become available for graphical guests.
 *  - verboseConsole: console echoes every engine event with timestamps.
 */
object MultiverseFlags {

    var experimentalAndroidGuest by mutableStateOf(false)
        private set
    var tcgMultiThread by mutableStateOf(false)
        private set
    var guestNetworkingUser by mutableStateOf(false)
        private set
    var guestDisplayVnc by mutableStateOf(false)
        private set
    var verboseConsole by mutableStateOf(false)
        private set

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        val p = context.getSharedPreferences("multiverse_flags", Context.MODE_PRIVATE)
        prefs = p
        experimentalAndroidGuest = p.getBoolean("experimental_android_guest", false)
        tcgMultiThread = p.getBoolean("tcg_multi_thread", false)
        guestNetworkingUser = p.getBoolean("guest_networking_user", false)
        guestDisplayVnc = p.getBoolean("guest_display_vnc", false)
        verboseConsole = p.getBoolean("verbose_console", false)
    }

    fun updateExperimentalAndroidGuest(value: Boolean) = update("experimental_android_guest", value) { experimentalAndroidGuest = it }
    fun updateTcgMultiThread(value: Boolean) = update("tcg_multi_thread", value) { tcgMultiThread = it }
    fun updateGuestNetworkingUser(value: Boolean) = update("guest_networking_user", value) { guestNetworkingUser = it }
    fun updateGuestDisplayVnc(value: Boolean) = update("guest_display_vnc", value) { guestDisplayVnc = it }
    fun updateVerboseConsole(value: Boolean) = update("verbose_console", value) { verboseConsole = it }

    private inline fun update(key: String, value: Boolean, setter: (Boolean) -> Unit) {
        setter(value)
        prefs?.edit()?.putBoolean(key, value)?.apply()
    }
}
