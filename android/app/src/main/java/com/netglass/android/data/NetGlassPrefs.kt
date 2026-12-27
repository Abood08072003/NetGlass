package com.netglass.android.data

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

class NetGlassPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("netglass_prefs", Context.MODE_PRIVATE)

    var routerHost: String
        get() = prefs.getString("router_host", "192.168.1.1")?.trim().orEmpty().ifEmpty { "192.168.1.1" }
        set(value) = prefs.edit().putString("router_host", value.trim().ifEmpty { "192.168.1.1" }).apply()

    var remoteUrl: String
        get() = prefs.getString("remote_url", "")?.trim().orEmpty()
        set(value) = prefs.edit().putString("remote_url", value.trim()).apply()

    var apiToken: String
        get() = prefs.getString("api_token", "")?.trim().orEmpty()
        set(value) = prefs.edit().putString("api_token", value.trim()).apply()

    var cfClientId: String
        get() = prefs.getString("cf_client_id", "")?.trim().orEmpty()
        set(value) = prefs.edit().putString("cf_client_id", value.trim()).apply()

    var cfClientSecret: String
        get() = prefs.getString("cf_client_secret", "")?.trim().orEmpty()
        set(value) = prefs.edit().putString("cf_client_secret", value.trim()).apply()

    var autoRemoteFallback: Boolean
        get() = prefs.getBoolean("auto_remote_fallback", true)
        set(value) = prefs.edit().putBoolean("auto_remote_fallback", value).apply()

    var themeId: String
        get() = prefs.getString("theme_id", "auto_system") ?: "auto_system"
        set(value) = prefs.edit().putString("theme_id", value).apply()

    var lang: String
        get() {
            val saved = prefs.getString("lang", null)
            if (saved == "ar" || saved == "en") return saved
            return if (Locale.getDefault().language.equals("ar", ignoreCase = true)) "ar" else "en"
        }
        set(value) = prefs.edit().putString("lang", value).apply()

    var refreshSec: Int
        get() = prefs.getInt("refresh_sec", 3)
        set(value) = prefs.edit().putInt("refresh_sec", value).apply()

    var alertsEnabled: Boolean
        get() = prefs.getBoolean("alerts_enabled", true)
        set(value) = prefs.edit().putBoolean("alerts_enabled", value).apply()

    var liveSpeedNotif: Boolean
        get() = prefs.getBoolean("live_speed_notif", false)
        set(value) = prefs.edit().putBoolean("live_speed_notif", value).apply()

    var biometricLock: Boolean
        get() = prefs.getBoolean("biometric_lock", false)
        set(value) = prefs.edit().putBoolean("biometric_lock", value).apply()

    var deviceSort: String
        get() = prefs.getString("device_sort", "usage") ?: "usage"
        set(value) = prefs.edit().putString("device_sort", value).apply()

    var notifPrompted: Boolean
        get() = prefs.getBoolean("notif_prompted", false)
        set(value) = prefs.edit().putBoolean("notif_prompted", value).apply()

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

    fun syncApiConfig() {
        NetGlassApi.configureAuth(
            remoteUrl = remoteUrl,
            apiToken = apiToken,
            cfClientId = cfClientId,
            cfClientSecret = cfClientSecret,
            autoFallback = autoRemoteFallback,
        )
    }
}
