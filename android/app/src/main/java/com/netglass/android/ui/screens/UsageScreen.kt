package com.netglass.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.DeviceItem
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.components.StackedUsageBarChart
import com.netglass.android.ui.components.UsageDonutRing
import com.netglass.android.ui.theme.LocalNetGlassPalette
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageScreen(ui: MainUiState, vm: MainViewModel) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val s = ui.summary
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)

    val periods = listOf(
        "hour" to if (ar) "ساعة" else "1h",
        "day" to if (ar) "اليوم" else "Day",
        "week" to if (ar) "7 أيام" else "7d",
        "month" to if (ar) "الشهر" else "Month",
        "quarter" to if (ar) "90 يوم" else "90d",
        "nlbw_month" to if (ar) "الإجمالي الشهري" else "Full Mo",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Period filter chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                periods.forEach { (key, lbl) ->
                    val sel = ui.period == key
                    FilterChip(
                        selected = sel,
                        onClick = { vm.setPeriod(key) },
                        label = { Text(lbl, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = pal.accent.copy(alpha = 0.2f),
                            selectedLabelColor = pal.accent,
                            containerColor = pal.card,
                            labelColor = pal.textDim,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = sel,
                            borderColor = pal.cardBorder,
                            selectedBorderColor = pal.accent,
                        ),
                    )
                }
            }
        }

        // Network filter chips
        if (s != null && s.lans.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val allSel = ui.netFilter == "all"
                    FilterChip(
                        selected = allSel,
                        onClick = { vm.setNetFilter("all") },
                        label = { Text(if (ar) "كل الشبكات" else "All Nets", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = pal.dlColor.copy(alpha = 0.2f),
                            selectedLabelColor = pal.dlColor,
                            containerColor = pal.card,
                            labelColor = pal.textDim,
                        ),
                    )
                    s.lans.forEach { ln ->
                        val sel = ui.netFilter == ln.name
                        FilterChip(
                            selected = sel,
                            onClick = { vm.setNetFilter(ln.name) },
                            label = { Text(ln.shortLabel.ifEmpty { ln.name }, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = pal.dlColor.copy(alpha = 0.2f),
                                selectedLabelColor = pal.dlColor,
                                containerColor = pal.card,
                                labelColor = pal.textDim,
                            ),
                        )
                    }
                }
            }
        }

        if (ui.isLoading && s == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = pal.accent)
                }
            }
            return@LazyColumn
        }

        if (ui.error != null && s == null) {
            item {
                Surface(
                    color = pal.card,
                    shape = cardShape,
                    border = BorderStroke(1.dp, pal.danger.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (ar) "تعذّر الاتصال بالراوتر (${ui.routerHost})" else "Cannot reach router (${ui.routerHost})",
                            color = pal.text,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(ui.error, color = pal.textDim, fontSize = 12.sp)
                        Button(
                            onClick = { vm.refreshAll() },
                            colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
                        ) {
                            Text(if (ar) "إعادة المحاولة" else "Retry")
                        }
                    }
                }
            }
            return@LazyColumn
        }

        if (s != null) {
            // Chart Card
            item {
                Surface(
                    color = pal.card,
                    shape = cardShape,
                    border = BorderStroke(1.dp, pal.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(14.dp)) {
                        StackedUsageBarChart(points = s.timeline)
                    }
                }
            }

            // Donut + DL/UL + Per-Net Split Card
            item {
                Surface(
                    color = pal.card,
                    shape = cardShape,
                    border = BorderStroke(1.dp, pal.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column {
                                Text("↓ ${if (ar) "تحميل" else "Download"}", color = pal.dlColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(NetGlassApi.fmtBytes(s.totals.rx), color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("↑ ${if (ar) "رفع" else "Upload"}", color = pal.ulColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(NetGlassApi.fmtBytes(s.totals.tx), color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        UsageDonutRing(rx = s.totals.rx, tx = s.totals.tx)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                            s.lans.take(3).forEach { ln ->
                                val v = s.totals.byNet[ln.name] ?: ln.total
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(ln.shortLabel.ifEmpty { ln.name }, color = pal.textDim, fontSize = 11.sp)
                                    Text(NetGlassApi.fmtBytes(v), color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Search input
            item {
                OutlinedTextField(
                    value = ui.searchQuery,
                    onValueChange = { vm.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = pal.textDim) },
                    placeholder = { Text(if (ar) "ابحث باسم الجهاز أو IP أو MAC..." else "Search name, IP or MAC...", fontSize = 13.sp, color = pal.textDim) },
                )
            }

            val q = ui.searchQuery.trim().lowercase()
            val filtered = s.devices.filter { d ->
                q.isEmpty() || "${d.name} ${d.hostname} ${d.mac} ${d.ips.joinToString(" ")} ${d.currentSsid}".lowercase().contains(q)
            }
            val maxDev = max(1L, filtered.maxOfOrNull { it.total } ?: 1L)

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (ar) "الأجهزة" else "Devices",
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Surface(color = pal.elev, shape = RoundedCornerShape(99.dp)) {
                        Text(
                            "${filtered.size}",
                            color = pal.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(color = pal.card, shape = cardShape, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (ar) "لا توجد أجهزة مطابقة" else "No matching devices",
                            color = pal.textDim,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
            } else {
                items(filtered, key = { it.mac }) { dev ->
                    DeviceRowCard(
                        dev = dev,
                        maxTotal = maxDev,
                        ar = ar,
                        onClick = { vm.openDevice(dev) },
                    )
                }
            }
        }
    }

    // Device Detail Bottom Sheet
    ui.selectedDevice?.let { dev ->
        DeviceDetailSheet(
            dev = dev,
            ar = ar,
            onDismiss = { vm.openDevice(null) },
            onKick = { vm.kickDevice(dev.mac) },
            onRename = { newName -> vm.renameDevice(dev.mac, newName) },
            onQuickBlock = {
                vm.saveRule(
                    mapOf(
                        "macs" to dev.macs.joinToString(","),
                        "label" to dev.name,
                        "network" to "all",
                        "type" to "internet",
                        "enabled" to "1",
                    )
                ) { vm.openDevice(null) }
            },
            onQuickLimit = { dlKbps, ulKbps ->
                vm.saveRule(
                    mapOf(
                        "macs" to dev.macs.joinToString(","),
                        "label" to dev.name,
                        "network" to "all",
                        "type" to "speed",
                        "dl_kbps" to dlKbps.toString(),
                        "ul_kbps" to ulKbps.toString(),
                        "enabled" to "1",
                    )
                ) { vm.openDevice(null) }
            },
        )
    }
}

@Composable
private fun DeviceRowCard(
    dev: DeviceItem,
    maxTotal: Long,
    ar: Boolean,
    onClick: () -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    val ratio = (dev.total.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f)
    val iconVec = when (dev.icon) {
        "phone", "tablet" -> Icons.Rounded.Smartphone
        "laptop" -> Icons.Rounded.Laptop
        "tv" -> Icons.Rounded.Tv
        "router" -> Icons.Rounded.Router
        else -> Icons.Rounded.Devices
    }

    Surface(
        color = pal.card,
        shape = RoundedCornerShape(pal.cardRadiusDp.dp),
        border = BorderStroke(1.dp, if (dev.blocksCount > 0) pal.danger.copy(alpha = 0.45f) else pal.cardBorder),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.elev),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(iconVec, contentDescription = null, tint = if (dev.online) pal.accent else pal.textDim, modifier = Modifier.size(22.dp))
                    if (dev.online) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(pal.green),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        dev.name,
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (dev.ips.isNotEmpty()) {
                            Text(dev.ips.first(), color = pal.textDim, fontSize = 11.sp)
                        }
                        if (dev.currentSsid.isNotEmpty()) {
                            Text("• ${dev.currentSsid}", color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (dev.signal != 0) {
                            Text("• ${dev.signal} dBm", color = pal.green, fontSize = 11.sp)
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(NetGlassApi.fmtBytes(dev.total), color = pal.text, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                    if (dev.liveRxBps > 0 || dev.liveTxBps > 0) {
                        Text("↓${NetGlassApi.fmtSpeed(dev.liveRxBps)}", color = pal.ulColor, fontSize = 10.sp)
                    } else if (dev.blocksCount > 0) {
                        Text(if (ar) "محجوب/مقيّد" else "Controlled", color = pal.danger, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                color = if (dev.blocksCount > 0) pal.danger else pal.dlColor,
                trackColor = pal.cardBorder.copy(alpha = 0.35f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceDetailSheet(
    dev: DeviceItem,
    ar: Boolean,
    onDismiss: () -> Unit,
    onKick: () -> Unit,
    onRename: (String) -> Unit,
    onQuickBlock: () -> Unit,
    onQuickLimit: (Int, Int) -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    var nameInput by remember(dev.mac) { mutableStateOf(dev.alias.ifEmpty { dev.hostname }) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = pal.elev,
        contentColor = pal.text,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(dev.name, color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "${dev.mac.uppercase()}  •  ${dev.ips.joinToString(", ")}",
                color = pal.textDim,
                fontSize = 12.sp,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("↓ ${NetGlassApi.fmtBytes(dev.rx)}", color = pal.dlColor, fontWeight = FontWeight.Bold)
                Text("↑ ${NetGlassApi.fmtBytes(dev.tx)}", color = pal.ulColor, fontWeight = FontWeight.Bold)
                Text(
                    if (dev.online) (if (ar) "● متصل" else "● Online") else (if (ar) "غير متصل" else "Offline"),
                    color = if (dev.online) pal.green else pal.textDim,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onQuickBlock,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = pal.danger, contentColor = Color.White),
                ) {
                    Text(if (ar) "حجب الإنترنت" else "Block Net", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onKick, modifier = Modifier.weight(1f)) {
                    Text(if (ar) "فصل واي فاي" else "Kick Wi-Fi", color = pal.amber, fontSize = 12.sp)
                }
            }

            Text(if (ar) "تحديد سرعة سريع:" else "Quick speed limit:", color = pal.textDim, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Triple("1M", 1024, 512), Triple("2M", 2048, 1024), Triple("5M", 5120, 2048)).forEach { (lbl, dl, ul) ->
                    OutlinedButton(onClick = { onQuickLimit(dl, ul) }, modifier = Modifier.weight(1f)) {
                        Text(lbl, color = pal.accent, fontSize = 12.sp)
                    }
                }
            }

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (ar) "إعادة تسمية الجهاز" else "Rename Device") },
                singleLine = true,
            )
            Button(
                onClick = { if (nameInput.isNotBlank()) onRename(nameInput.trim()) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
            ) {
                Text(if (ar) "حفظ الاسم" else "Save Name", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
