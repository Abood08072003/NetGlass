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
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.netglass.android.MainActivity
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
            val resp = NetGlassApi.getAlerts(prefs.routerHost)
            val prevTs = prefs.lastAlertTs
            val fresh = resp.alerts.filter { it.ts > prevTs }.sortedBy { it.ts }

            if (prevTs == 0L) {
                // First run: seed watermark without flooding user with old alerts
                val maxTs = resp.alerts.maxOfOrNull { it.ts } ?: 0L
                if (maxTs > 0L) prefs.lastAlertTs = maxTs
                return Result.success()
            }

            if (fresh.isNotEmpty()) {
                postNotifications(applicationContext, fresh.size, fresh.last().let {
                    val ar = prefs.lang == "ar"
                    when (it.type) {
                        "new_device" -> if (ar) "جهاز جديد: ${it.name.ifEmpty { it.mac }}" else "New device: ${it.name.ifEmpty { it.mac }}"
                        "quota_exceeded" -> if (ar) "تجاوز حد الاستهلاك: ${it.name}" else "Quota exceeded: ${it.name}"
                        "schedule_active" -> if (ar) "بدء الحجب المجدول: ${it.name}" else "Scheduled block: ${it.name}"
                        "low_storage" -> if (ar) "تحذير: مساحة الراوتر ممتلئة (${it.usePct}%)" else "Low router storage (${it.usePct}%)"
                        else -> it.name.ifEmpty { it.type }
                    }
                })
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

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_ID,
                        "NetGlass Alerts",
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ).apply {
                        description = "Router alerts: new devices, quotas, schedules, and storage warnings"
                    }
                    nm.createNotificationChannel(ch)
                }
            }
        }

        fun postNotifications(context: Context, count: Int, latestText: String) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val title = if (count > 1) "NetGlass ($count تنبيهات)" else "NetGlass"
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(title)
                .setContentText(latestText)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(4201, notif)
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
