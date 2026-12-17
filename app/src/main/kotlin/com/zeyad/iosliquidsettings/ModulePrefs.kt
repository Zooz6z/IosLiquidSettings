package com.zeyad.iosliquidsettings

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import de.robv.android.xposed.XSharedPreferences

/**
 * Shared preference bridge between the Liquid Glass Web UI (PreviewActivity)
 * and hooked system processes (com.android.settings & com.android.systemui).
 */
object ModulePrefs {

    const val PKG = "com.zeyad.iosliquidsettings"
    const val PREFS_NAME = "ios_liquid_prefs"

    const val KEY_ENABLE_SETTINGS = "enable_settings_ui"
    const val KEY_ENABLE_STATUSBAR = "enable_statusbar_ui"
    const val KEY_SB_FORCE_5G = "statusbar_force_5g"
    const val KEY_SB_HIDE_BT = "statusbar_hide_bt"
    const val KEY_SB_IOS_SIGNAL = "statusbar_ios_signal"
    const val KEY_SB_IOS_WIFI = "statusbar_ios_wifi"
    const val KEY_SB_IOS_BATTERY = "statusbar_ios_battery"
    const val KEY_SB_IOS_CLOCK = "statusbar_ios_clock"

    @Volatile
    private var xPrefs: XSharedPreferences? = null

    @Volatile
    private var lastReloadMs: Long = 0L

    private fun getXPrefs(): XSharedPreferences? {
        val now = SystemClock.uptimeMillis()
        var p = xPrefs
        if (p == null) {
            p = try {
                XSharedPreferences(PKG, PREFS_NAME).apply {
                    makeWorldReadable()
                }
            } catch (_: Throwable) {
                null
            }
            xPrefs = p
            lastReloadMs = now
        } else if (now - lastReloadMs > 1500L) {
            try {
                p.reload()
            } catch (_: Throwable) {
            }
            lastReloadMs = now
        }
        return p
    }

    fun getBool(key: String, defaultValue: Boolean = true): Boolean {
        return try {
            val p = getXPrefs()
            if (p != null && p.file.canRead()) {
                p.getBoolean(key, defaultValue)
            } else {
                defaultValue
            }
        } catch (_: Throwable) {
            defaultValue
        }
    }

    @Suppress("DEPRECATION")
    fun openWritablePrefs(context: Context): Pair<SharedPreferences, Boolean> {
        return try {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE)
            sp to true
        } catch (_: SecurityException) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) to false
        } catch (_: Throwable) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) to false
        }
    }

    fun enableSettingsUi(): Boolean = getBool(KEY_ENABLE_SETTINGS, true)
    fun enableStatusBarUi(): Boolean = getBool(KEY_ENABLE_STATUSBAR, true)
    fun force5g(): Boolean = getBool(KEY_SB_FORCE_5G, true)
    fun hideBluetooth(): Boolean = getBool(KEY_SB_HIDE_BT, true)
    fun iosSignal(): Boolean = getBool(KEY_SB_IOS_SIGNAL, true)
    fun iosWifi(): Boolean = getBool(KEY_SB_IOS_WIFI, true)
    fun iosBattery(): Boolean = getBool(KEY_SB_IOS_BATTERY, true)
    fun iosClock(): Boolean = getBool(KEY_SB_IOS_CLOCK, true)
}
