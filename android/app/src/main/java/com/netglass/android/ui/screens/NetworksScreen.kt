package com.netglass.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.WanPingItem
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.theme.LocalNetGlassPalette
import com.netglass.android.ui.theme.NetGlassPalette
import java.util.Locale

@Composable
fun NetworksScreen(ui: MainUiState, vm: MainViewModel) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val s = ui.summary
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)
    val pingByWan = ui.wanPings.associateBy { it.name }

    LaunchedEffect(Unit) {
        if (ui.wanPings.isEmpty()) vm.loadWanPing()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // WAN Uplinks + Live Ping Monitor at the top for immediate visibility
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (ar) "خطوط الإنترنت والبينغ (WAN Ping)" else "WAN Uplinks & Ping",
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    IconButton(
                        onClick = { vm.loadWanPing(force = true) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        if (ui.wanPingLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = pal.accent, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        if (ar) "خادم الفحص:" else "Target:",
                        color = pal.textDim,
                        fontSize = 11.5.sp,
                    )
                    listOf("8.8.8.8", "1.1.1.1", "9.9.9.9").forEach { tgt ->
                        val sel = ui.wanPingTarget == tgt
                        Surface(
                            color = if (sel) pal.accent.copy(alpha = 0.18f) else pal.card,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (sel) pal.accent else pal.cardBorder),
                            modifier = Modifier.clickable { vm.setWanPingTarget(tgt) },
                        ) {
                            Text(
                                NetGlassApi.ltr(tgt),
                                color = if (sel) pal.accent else pal.textDim,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        val displayWans = if (ui.wanPings.isNotEmpty()) {
            ui.wanPings.map { wp ->
                val base = s?.wans?.find { it.name == wp.name }
                com.netglass.android.data.WanInfo(
                    name = wp.name,
                    device = wp.device.ifEmpty { base?.device.orEmpty() },
                    proto = wp.proto.ifEmpty { base?.proto.orEmpty() },
                    ip = wp.ip.ifEmpty { base?.ip.orEmpty() },
                    up = wp.up,
                    rxBps = base?.rxBps ?: 0L,
                    txBps = base?.txBps ?: 0L,
                )
            }
        } else {
            s?.wans.orEmpty()
        }

        items(displayWans, key = { "wan_${it.name}" }) { wn ->
            val ping = pingByWan[wn.name]
            val pColor = pingQualityColor(ping, wn.up, pal)
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (wn.up) pal.green else pal.danger))
                            Text(wn.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text(
                                if (wn.up) (if (ar) "متصل" else "UP") else (if (ar) "مفصول" else "DOWN"),
                                color = if (wn.up) pal.green else pal.danger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            NetGlassApi.ltr("${wn.proto} • ${wn.ip.ifEmpty { wn.device }}"),
                            color = pal.textDim,
                            fontSize = 11.5.sp,
                        )
                        if (ping != null && ping.status == "ok") {
                            val lossLabel = if (ping.lossPct > 0) " • ${ping.lossPct}% loss" else ""
                            Text(
                                NetGlassApi.ltr("min ${fmtMs(ping.minMs)} / max ${fmtMs(ping.maxMs)} ms$lossLabel"),
                                color = pal.textDim,
                                fontSize = 10.5.sp,
                            )
                        }
                    }

                    // Ping ms Pill Badge
                    Surface(
                        color = pColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, pColor.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                when {
                                    !wn.up -> if (ar) "مفصول" else "OFF"
                                    ping == null -> "..."
                                    ping.status == "ok" -> NetGlassApi.ltr("${fmtMs(ping.avgMs)} ms")
                                    else -> if (ar) "لا استجابة" else "Timeout"
                                },
                                color = pColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                NetGlassApi.ltr(ui.wanPingTarget),
                                color = pal.textDim,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                if (ar) "شبكات الواي فاي (SSIDs)" else "Wi-Fi Networks (SSIDs)",
                color = pal.text,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        items(s?.ssids.orEmpty(), key = { "ssid_${it.ifname}" }) { ss ->
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(ss.ssid, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            NetGlassApi.ltr("${ss.band} • CH ${ss.channel} • ${ss.network}") + " (${ss.onlineCount} ${if (ar) "متصل" else "online"})",
                            color = pal.textDim,
                            fontSize = 11.5.sp,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(NetGlassApi.fmtBytesCompact(ss.total), color = pal.accent, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, softWrap = false)
                        Text(NetGlassApi.ltr("↓ ${NetGlassApi.fmtSpeed(ss.liveDlBps)}"), color = pal.textDim, fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        item {
            Text(if (ar) "الشبكات الفرعية (LAN)" else "LAN Subnets", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        }
        items(s?.lans.orEmpty(), key = { "lan_${it.name}" }) { ln ->
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(ln.label, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            NetGlassApi.ltr("${ln.device} • ${ln.cidr}") + " • ${ln.onlineCount} ${if (ar) "متصل" else "online"}",
                            color = pal.textDim,
                            fontSize = 11.5.sp,
                        )
                    }
                    Text(NetGlassApi.fmtBytesCompact(ln.total), color = pal.dlColor, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

internal fun pingQualityColor(ping: WanPingItem?, isUp: Boolean, pal: NetGlassPalette): Color = when {
    !isUp -> pal.danger
    ping == null -> pal.textDim
    ping.status != "ok" -> pal.danger
    ping.avgMs < 60.0 -> pal.green
    ping.avgMs < 140.0 -> pal.amber
    else -> pal.danger
}

internal fun fmtMs(ms: Double): String =
    if (ms >= 100.0) String.format(Locale.US, "%.0f", ms) else String.format(Locale.US, "%.1f", ms)
