package com.netglass.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
        val host = prefs.routerHost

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

        val views = RemoteViews(context.packageName, R.layout.widget_netglass).apply {
            setOnClickPendingIntent(R.id.widget_root, openAppPi)
            setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPi)
        }

        try {
            val live = NetGlassApi.getLive(host)
            val summary = NetGlassApi.getSummary(host, "day", "all")
            views.setTextViewText(R.id.widget_dl, NetGlassApi.fmtSpeed(live.wanRxBps))
            views.setTextViewText(R.id.widget_ul, NetGlassApi.fmtSpeed(live.wanTxBps))
            views.setTextViewText(R.id.widget_today, NetGlassApi.fmtBytes(summary.totals.total))
            views.setTextViewText(R.id.widget_online, "● ${live.onlineClients.size}")
            views.setTextViewText(R.id.widget_status, "$host • متصل")
        } catch (_: Exception) {
            views.setTextViewText(R.id.widget_status, "$host • غير متصل")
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
