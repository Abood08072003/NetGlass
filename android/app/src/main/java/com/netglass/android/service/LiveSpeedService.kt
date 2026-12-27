package com.netglass.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.netglass.android.MainActivity
import com.netglass.android.R
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.NetGlassPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LiveSpeedService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            NetGlassPrefs(this).liveSpeedNotif = false
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel(this)
        val initial = buildNotification("↓ 0 B/s  •  ↑ 0 B/s", NetGlassPrefs(this).routerHost)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, initial)
        }

        loopJob?.cancel()
        loopJob = scope.launch {
            val prefs = NetGlassPrefs(this@LiveSpeedService)
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            while (isActive) {
                try {
                    prefs.syncApiConfig()
                    val live = NetGlassApi.getLive(prefs.routerHost)
                    val title = "↓ ${NetGlassApi.fmtSpeed(live.wanRxBps)}  •  ↑ ${NetGlassApi.fmtSpeed(live.wanTxBps)}"
                    val endpointLabel = if (NetGlassApi.usingRemote) "☁️" else prefs.routerHost
                    val sub = if (prefs.lang == "ar") "${live.onlineClients.size} أجهزة متصلة • $endpointLabel"
                    else "${live.onlineClients.size} online • $endpointLabel"
                    nm.notify(NOTIF_ID, buildNotification(title, sub))
                } catch (_: Exception) {
                    val sub = if (prefs.lang == "ar") "غير متصل بالراوتر (${prefs.routerHost})"
                    else "Router unreachable (${prefs.routerHost})"
                    nm.notify(NOTIF_ID, buildNotification("NetGlass", sub))
                }
                delay(3_000L)
            }
        }
        return START_STICKY
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openPi = PendingIntent.getActivity(
            this, 20,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this, 21,
            Intent(this, LiveSpeedService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopLabel = if (NetGlassPrefs(this).lang == "ar") "إيقاف" else "Stop"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_netglass)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openPi)
            .addAction(0, stopLabel, stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        loopJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "netglass_live_speed"
        const val NOTIF_ID = 4301
        const val ACTION_STOP = "com.netglass.android.ACTION_STOP_LIVE_SPEED"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_ID,
                        "NetGlass Live Speed",
                        NotificationManager.IMPORTANCE_LOW,
                    ).apply {
                        description = "Live router download/upload speed indicator"
                        setShowBadge(false)
                    }
                    nm.createNotificationChannel(ch)
                }
            }
        }

        fun start(context: Context) {
            val intent = Intent(context, LiveSpeedService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LiveSpeedService::class.java))
        }
    }
}
