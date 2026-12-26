package com.netglass.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.theme.LocalNetGlassPalette

@Composable
fun NetworksScreen(ui: MainUiState) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val s = ui.summary
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(if (ar) "شبكات الواي فاي (SSIDs)" else "Wi-Fi Networks (SSIDs)", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        items(s?.ssids.orEmpty()) { ss ->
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
            Text(if (ar) "الشبكات الفرعية (LAN)" else "LAN Subnets", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        }
        items(s?.lans.orEmpty()) { ln ->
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

        item {
            Text(if (ar) "خطوط الإنترنت (WAN)" else "WAN Uplinks", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        }
        items(s?.wans.orEmpty()) { wn ->
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(wn.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(NetGlassApi.ltr("${wn.proto} • ${wn.ip.ifEmpty { wn.device }}"), color = pal.textDim, fontSize = 11.5.sp)
                    }
                    Text(
                        if (wn.up) (if (ar) "● متصل" else "● UP") else (if (ar) "مفصول" else "DOWN"),
                        color = if (wn.up) pal.green else pal.danger,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}
