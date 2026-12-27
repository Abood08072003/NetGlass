package com.netglass.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.widget.RemoteViews
import com.netglass.android.MainActivity
import com.netglass.android.R
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.NetGlassPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NetGlassWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, mgr, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, NetGlassWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateAllWidgets(context, mgr, ids)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private suspend fun updateAllWidgets(
        context: Context,
        mgr: AppWidgetManager,
        ids: IntArray,
    ) {
        val prefs = NetGlassPrefs(context)
        prefs.syncApiConfig()
        val host = prefs.routerHost
        val ar = prefs.lang == "ar"

        val sysNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val isLight = when (prefs.themeId) {
            "daylight", "glass_daylight" -> true
            "auto_system", "material_you" -> !sysNight
            else -> false
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPi = PendingIntent.getActivity(
            context, 10, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val refreshIntent = Intent(context, NetGlassWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPi = PendingIntent.getBroadcast(
            context, 11, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val textPrimary = Color.parseColor(if (isLight) "#0F172A" else "#F5F5F7")
        val textDim = Color.parseColor(if (isLight) "#475569" else "#A1A1AA")
        val dlCol = Color.parseColor(if (isLight) "#2563EB" else "#0A84FF")
        val ulCol = Color.parseColor(if (isLight) "#0D9488" else "#30D158")

        val views = RemoteViews(context.packageName, R.layout.widget_netglass).apply {
            setInt(R.id.widget_root, "setBackgroundResource", if (isLight) R.drawable.widget_bg_light else R.drawable.widget_bg)
            setImageViewResource(R.id.widget_logo, if (isLight) R.drawable.ic_brand_light else R.drawable.ic_brand_dark)
            setTextColor(R.id.widget_title, textPrimary)
            setTextColor(R.id.widget_today, textPrimary)
            setTextColor(R.id.widget_dl, dlCol)
            setTextColor(R.id.widget_ul, ulCol)
            setTextColor(R.id.widget_status, textDim)
            setTextColor(R.id.widget_lbl_dl, textDim)
            setTextColor(R.id.widget_lbl_ul, textDim)
            setTextColor(R.id.widget_lbl_today, textDim)
            setOnClickPendingIntent(R.id.widget_root, openAppPi)
            setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPi)
        }

        try {
            val live = NetGlassApi.getLive(host)
            val summary = NetGlassApi.getSummary(host, "day", "all")
            views.setTextViewText(R.id.widget_dl, NetGlassApi.fmtSpeed(live.wanRxBps))
            views.setTextViewText(R.id.widget_ul, NetGlassApi.fmtSpeed(live.wanTxBps))
            views.setTextViewText(R.id.widget_today, NetGlassApi.fmtBytesCompact(summary.totals.total))
            views.setTextViewText(R.id.widget_online, "● ${live.onlineClients.size}")
            val onlineLbl = if (ar) "متصل" else "Online"
            views.setTextViewText(R.id.widget_status, NetGlassApi.ltr(host) + " • $onlineLbl")
        } catch (_: Exception) {
            val offlineLbl = if (ar) "غير متصل" else "Offline"
            views.setTextViewText(R.id.widget_status, NetGlassApi.ltr(host) + " • $offlineLbl")
        }

        ids.forEach { mgr.updateAppWidget(it, views) }
    }

    companion object {
        const val ACTION_REFRESH = "com.netglass.android.ACTION_WIDGET_REFRESH"

        fun triggerRefresh(context: Context) {
            val intent = Intent(context, NetGlassWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            context.sendBroadcast(intent)
        }
    }
}
