package com.netglass.android.data

import android.content.Context
import android.content.SharedPreferences

class NetGlassPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("netglass_prefs", Context.MODE_PRIVATE)

    var routerHost: String
        get() = prefs.getString("router_host", "192.168.1.1")?.trim().orEmpty().ifEmpty { "192.168.1.1" }
        set(value) = prefs.edit().putString("router_host", value.trim().ifEmpty { "192.168.1.1" }).apply()

    var themeId: String
        get() = prefs.getString("theme_id", "auto_system") ?: "auto_system"
        set(value) = prefs.edit().putString("theme_id", value).apply()

    var lang: String
        get() = prefs.getString("lang", "ar") ?: "ar"
        set(value) = prefs.edit().putString("lang", value).apply()

    var refreshSec: Int
        get() = prefs.getInt("refresh_sec", 3)
        set(value) = prefs.edit().putInt("refresh_sec", value).apply()

    var alertsEnabled: Boolean
        get() = prefs.getBoolean("alerts_enabled", true)
        set(value) = prefs.edit().putBoolean("alerts_enabled", value).apply()

    var hideRouterMacs: Boolean
        get() = prefs.getBoolean("hide_router_macs", true)
        set(value) = prefs.edit().putBoolean("hide_router_macs", value).apply()

    var lastEffectiveLight: Boolean
        get() = prefs.getBoolean("last_effective_light", false)
        set(value) = prefs.edit().putBoolean("last_effective_light", value).apply()

    var lastAlertTs: Long
        get() = prefs.getLong("last_alert_ts", 0L)
        set(value) = prefs.edit().putLong("last_alert_ts", value).apply()

    var sshUser: String
        get() = prefs.getString("ssh_user", "root") ?: "root"
        set(value) = prefs.edit().putString("ssh_user", value.trim().ifEmpty { "root" }).apply()
}
