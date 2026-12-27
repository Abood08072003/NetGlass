package com.netglass.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.components.LiveWaveChart
import com.netglass.android.ui.theme.LocalNetGlassPalette

@Composable
fun LiveScreen(ui: MainUiState, vm: MainViewModel) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val live = ui.live
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)

    LaunchedEffect(Unit) {
        if (ui.wanPings.isEmpty()) vm.loadWanPing()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.dlColor.copy(alpha = 0.4f)), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(if (ar) "↓ التحميل الآن" else "↓ Live Download", color = pal.textDim, fontSize = 12.sp)
                        Text(NetGlassApi.fmtSpeed(live?.wanRxBps ?: 0L), color = pal.dlColor, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1, softWrap = false)
                    }
                }
                Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.ulColor.copy(alpha = 0.4f)), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(if (ar) "↑ الرفع الآن" else "↑ Live Upload", color = pal.textDim, fontSize = 12.sp)
                        Text(NetGlassApi.fmtSpeed(live?.wanTxBps ?: 0L), color = pal.ulColor, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Live WAN Ping strip
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            if (ar) "بينغ خطوط الإنترنت (${ui.wanPingTarget})" else "WAN Ping (${ui.wanPingTarget})",
                            color = pal.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                        IconButton(onClick = { vm.loadWanPing(force = true) }, modifier = Modifier.size(28.dp)) {
                            if (ui.wanPingLoading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = pal.accent, modifier = Modifier.size(15.dp))
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = pal.accent, modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    val pings = ui.wanPings
                    if (pings.isEmpty()) {
                        Text(
                            if (ar) "جاري قياس استجابة خطوط WAN..." else "Measuring WAN latency...",
                            color = pal.textDim,
                            fontSize = 11.5.sp,
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pings.forEach { wp ->
                                val c = pingQualityColor(wp, wp.up, pal)
                                Surface(
                                    color = c.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, c.copy(alpha = 0.35f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(c))
                                            Text(wp.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                        }
                                        Text(
                                            when {
                                                !wp.up -> if (ar) "مفصول" else "OFF"
                                                wp.status == "ok" -> NetGlassApi.ltr("${fmtMs(wp.avgMs)} ms")
                                                else -> if (ar) "توقّف" else "TO"
                                            },
                                            color = c,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (ar) "حركة البيانات المباشرة" else "Live Traffic Graph", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    LiveWaveChart(history = live?.speedHistory.orEmpty())
                }
            }
        }

        item {
            Text(
                "${if (ar) "الأجهزة المتصلة الآن" else "Online Now"} (${live?.onlineClients?.size ?: 0})",
                color = pal.text,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }

        items(live?.onlineClients.orEmpty(), key = { it.mac }) { c ->
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(c.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text(
                            NetGlassApi.ltr("${c.ip} • ${c.ssid} (${c.band}) • ${c.signal} dBm"),
                            color = pal.textDim,
                            fontSize = 11.sp,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(NetGlassApi.ltr("↓ ${NetGlassApi.fmtSpeed(c.liveRxBps)}"), color = pal.dlColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        Text(NetGlassApi.ltr("↑ ${NetGlassApi.fmtSpeed(c.liveTxBps)}"), color = pal.ulColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
