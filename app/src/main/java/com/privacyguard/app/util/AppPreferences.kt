package com.privacyguard.app.util

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight local settings store (SharedPreferences-backed). Keeps the project
 * dependency-free (no DataStore/Firebase) per the offline-first requirement.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("privacyguard_prefs", Context.MODE_PRIVATE)

    var demoModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_DEMO_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DEMO_MODE, value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS, value).apply()

    /** 0 = Low, 1 = Balanced, 2 = High sensitivity. Adjusts optical-scan confidence threshold. */
    var scanSensitivity: Int
        get() = prefs.getInt(KEY_SENSITIVITY, 1)
        set(value) = prefs.edit().putInt(KEY_SENSITIVITY, value).apply()

    companion object {
        private const val KEY_DEMO_MODE = "demo_mode_enabled"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_SENSITIVITY = "scan_sensitivity"
    }
}
