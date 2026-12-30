package com.netglass.android.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.netglass.android.MainActivity
import com.netglass.android.R
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.NetGlassPrefs
import java.util.concurrent.TimeUnit

class AlertPollWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = NetGlassPrefs(applicationContext)
        if (!prefs.alertsEnabled) return Result.success()

        return try {
            prefs.syncApiConfig()
            val resp = NetGlassApi.getAlerts(prefs.routerHost)
            val prevTs = prefs.lastAlertTs
            val fresh = resp.alerts.filter { it.ts > prevTs }.sortedBy { it.ts }

            if (prevTs == 0L) {
                val maxTs = resp.alerts.maxOfOrNull { it.ts } ?: 0L
                if (maxTs > 0L) prefs.lastAlertTs = maxTs
                return Result.success()
            }

            val ar = prefs.lang == "ar"
            fresh.takeLast(3).forEachIndexed { idx, alert ->
                val text = when (alert.type) {
                    "new_device" -> if (ar) "جهاز جديد انضم للشبكة: ${alert.name.ifEmpty { alert.mac }} (${alert.ssid.ifEmpty { alert.network }})"
                    else "New device joined: ${alert.name.ifEmpty { alert.mac }} (${alert.ssid.ifEmpty { alert.network }})"
                    "quota_exceeded" -> if (ar) "تجاوز حد الاستهلاك: ${alert.name}" else "Quota exceeded: ${alert.name}"
                    "schedule_active" -> if (ar) "بدء الحجب المجدول: ${alert.name}" else "Scheduled block: ${alert.name}"
                    "random_mac_kicked" -> if (ar) "تم طرد MAC عشوائي: ${alert.name.ifEmpty { alert.mac }} (${alert.ssid.ifEmpty { alert.network }})"
                    else "Randomized MAC kicked: ${alert.name.ifEmpty { alert.mac }} (${alert.ssid.ifEmpty { alert.network }})"
                    "low_storage" -> if (ar) "تحذير: مساحة الراوتر ممتلئة (${alert.usePct}%)" else "Low router storage (${alert.usePct}%)"
                    else -> alert.name.ifEmpty { alert.type }
                }
                val title = if (alert.type == "new_device") {
                    if (ar) "NetGlass — جهاز جديد" else "NetGlass — New Device"
                } else "NetGlass"

                postAlertNotification(
                    context = applicationContext,
                    notifId = 4200 + ((alert.ts % 900).toInt()) + idx,
                    title = title,
                    message = text,
                    mac = alert.mac,
                    deviceName = alert.name.ifEmpty { alert.mac },
                )
            }
            if (fresh.isNotEmpty()) {
                prefs.lastAlertTs = fresh.last().ts
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "netglass_alert_poll"
        const val CHANNEL_ID = "netglass_alerts"

        fun hasNotificationPermission(context: Context): Boolean {
            val enabledInSystem = NotificationManagerCompat.from(context).areNotificationsEnabled()
            if (!enabledInSystem) return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_ID,
                        "NetGlass Alerts",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Router alerts: new devices, quotas, schedules, and storage warnings"
                        enableVibration(true)
                    }
                    nm.createNotificationChannel(ch)
                }
            }
        }

        fun postAlertNotification(
            context: Context,
            notifId: Int,
            title: String,
            message: String,
            mac: String = "",
            deviceName: String = "",
        ) {
            ensureChannel(context)
            if (!hasNotificationPermission(context)) return

            val openPi = PendingIntent.getActivity(
                context, notifId,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_netglass)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)

            if (mac.isNotEmpty()) {
                val ar = NetGlassPrefs(context).lang == "ar"
                val blockIntent = Intent(context, AlertActionReceiver::class.java).apply {
                    action = AlertActionReceiver.ACTION_BLOCK_DEVICE
                    putExtra(AlertActionReceiver.EXTRA_MAC, mac)
                    putExtra(AlertActionReceiver.EXTRA_NAME, deviceName)
                    putExtra(AlertActionReceiver.EXTRA_NOTIF_ID, notifId)
                }
                val blockPi = PendingIntent.getBroadcast(
                    context, notifId + 1000, blockIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.addAction(0, if (ar) "حظر فوري" else "Block Now", blockPi)
            }

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notifId, builder.build())
        }

        fun postSimpleInfo(context: Context, message: String) {
            postAlertNotification(context, 4299, "NetGlass", message)
        }

        fun postNotifications(context: Context, count: Int, latestText: String, mac: String = "") {
            val ar = NetGlassPrefs(context).lang == "ar"
            val title = if (count > 1) {
                if (ar) "NetGlass ($count تنبيهات)" else "NetGlass ($count alerts)"
            } else "NetGlass"
            postAlertNotification(context, 4201, title, latestText, mac = mac, deviceName = latestText)
        }

        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (enabled) {
                ensureChannel(context)
                val req = PeriodicWorkRequestBuilder<AlertPollWorker>(15, TimeUnit.MINUTES).build()
                wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
            } else {
                wm.cancelUniqueWork(WORK_NAME)
            }
        }
    }
}
