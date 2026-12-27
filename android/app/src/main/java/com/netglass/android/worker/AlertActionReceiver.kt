package com.netglass.android.worker

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.NetGlassPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlertActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_BLOCK_DEVICE) return
        val mac = intent.getStringExtra(EXTRA_MAC).orEmpty()
        val name = intent.getStringExtra(EXTRA_NAME).orEmpty()
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        if (mac.isEmpty()) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = NetGlassPrefs(context)
                prefs.syncApiConfig()
                val ok = runCatching {
                    NetGlassApi.saveRule(
                        prefs.routerHost,
                        mapOf(
                            "macs" to mac,
                            "label" to name.ifEmpty { mac.uppercase() },
                            "network" to "all",
                            "type" to "internet",
                            "enabled" to "1",
                        ),
                    )
                }.getOrDefault(false)

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (notifId != 0) nm.cancel(notifId)

                val ar = prefs.lang == "ar"
                val msg = if (ok) {
                    if (ar) "تم حظر الجهاز بنجاح: ${name.ifEmpty { mac }}" else "Blocked: ${name.ifEmpty { mac }}"
                } else {
                    if (ar) "تعذّر حظر الجهاز: ${name.ifEmpty { mac }}" else "Failed to block: ${name.ifEmpty { mac }}"
                }
                AlertPollWorker.postSimpleInfo(context, msg)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_BLOCK_DEVICE = "com.netglass.android.ACTION_BLOCK_DEVICE"
        const val EXTRA_MAC = "extra_mac"
        const val EXTRA_NAME = "extra_name"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
