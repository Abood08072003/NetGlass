package com.netglass.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageScreen(ui: MainUiState, vm: MainViewModel) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val summary = ui.summary
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)

    var showPeriodMenu by remember { mutableStateOf(false) }
    var showNetMenu by remember { mutableStateOf(false) }

    val periods = listOf(
        "hour" to (if (ar) "آخر ساعة" else "Last Hour"),
        "day" to (if (ar) "اليوم" else "Today"),
        "week" to (if (ar) "7 أيام" else "7 Days"),
        "month" to (if (ar) "الشهر (يومي)" else "Month"),
        "quarter" to (if (ar) "3 أشهر" else "90 Days"),
        "custom" to (if (ar) "فترة مخصصة" else "Custom Range"),
        "nlbw_month" to (if (ar) "إجمالي الشهر" else "Month Total"),
    )
    val currentPeriodLabel = periods.find { it.first == ui.period }?.second ?: ui.period

    val networkOptions = buildList {
        add("all" to (if (ar) "كل الشبكات" else "All Networks"))
        summary?.lans?.forEach { ln ->
            add("net:${ln.name}" to ln.shortLabel.ifEmpty { ln.name })
        }
        summary?.ssids?.forEach { ss ->
            add("ssid:${ss.ssid}" to "${ss.ssid} (${ss.band})")
        }
    }
    val currentNetLabel = networkOptions.find { it.first == ui.netFilter }?.second ?: (if (ar) "كل الشبكات" else "All Networks")

    val allDevices = summary?.devices.orEmpty()
    val filteredDevices = remember(allDevices, ui.searchQuery) {
        val q = ui.searchQuery.trim().lowercase()
        if (q.isEmpty()) allDevices
        else allDevices.filter { d ->
            "${d.name} ${d.hostname} ${d.mac} ${d.ips.joinToString(" ")} ${d.currentSsid} ${d.currentNet}"
                .lowercase()
                .contains(q)
        }
    }
    val maxDevTotal = remember(filteredDevices) {
        filteredDevices.maxOfOrNull { it.total }?.coerceAtLeast(1L) ?: 1L
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        // Error banner if router unreachable
        if (ui.error != null) {
            item {
                Surface(
                    color = pal.danger.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, pal.danger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().clickable { vm.refreshAll() },
                ) {
                    Text(
                        if (ar) "تعذّر الاتصال بـ ${NetGlassApi.ltr(ui.routerHost)} — اضغط لإعادة المحاولة"
                        else "Cannot reach ${ui.routerHost} — tap to retry",
                        color = pal.danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        // Row 1: Dual side-by-side Dropdown Filter Row (exact Web/Stitch layout)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = pal.card,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, pal.cardBorder),
                        modifier = Modifier.fillMaxWidth().clickable { showPeriodMenu = true },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(currentPeriodLabel, color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = pal.textDim, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(expanded = showPeriodMenu, onDismissRequest = { showPeriodMenu = false }) {
                        periods.forEach { (k, lbl) ->
                            DropdownMenuItem(
                                text = { Text(lbl, fontWeight = if (ui.period == k) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    showPeriodMenu = false
                                    vm.setPeriod(k)
                                },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = pal.card,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, pal.cardBorder),
                        modifier = Modifier.fillMaxWidth().clickable { showNetMenu = true },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(currentNetLabel, color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = pal.textDim, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(expanded = showNetMenu, onDismissRequest = { showNetMenu = false }) {
                        networkOptions.forEach { (k, lbl) ->
                            DropdownMenuItem(
                                text = { Text(lbl, fontWeight = if (ui.netFilter == k) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    showNetMenu = false
                                    vm.setNetFilter(k)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Row 2: Date Navigator (‹ السبت، 26 ديسمبر ›)
        if (ui.period != "hour" && ui.period != "nlbw_month") {
            item {
                val dateLabel = remember(ui.period, ui.selectedDate, ui.customFrom, ui.customTo, summary?.date, summary?.today, ar) {
                    formatDateLabel(ui, ar)
                }
                val isAtToday = ui.period != "custom" && (ui.selectedDate.isEmpty() || ui.selectedDate == summary?.today)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = pal.card,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, pal.cardBorder),
                        modifier = Modifier.size(34.dp),
                    ) {
                        IconButton(
                            onClick = { if (ui.period == "custom") vm.setShowCustomRangePicker(true) else vm.shiftDate(-1) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(if (ar) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft, contentDescription = null, tint = pal.text, modifier = Modifier.size(20.dp))
                        }
                    }

                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .clickable {
                                if (ui.period == "custom") vm.setShowCustomRangePicker(true)
                                else vm.setShowDatePicker(true)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(dateLabel, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Surface(
                        color = pal.card,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, pal.cardBorder),
                        modifier = Modifier.size(34.dp),
                    ) {
                        IconButton(
                            enabled = !isAtToday,
                            onClick = { if (ui.period == "custom") vm.setShowCustomRangePicker(true) else vm.shiftDate(1) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                if (ar) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = if (isAtToday) pal.textDim.copy(alpha = 0.35f) else pal.text,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Row 3: Stacked Vertical Bar Chart Card
        item {
            Surface(
                color = pal.card,
                shape = cardShape,
                border = BorderStroke(1.dp, pal.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.padding(12.dp)) {
                    StackedUsageBarChart(points = summary?.timeline.orEmpty(), ar = ar)
                }
            }
        }

        // Row 4: 3-Column Summary Strip (EXACT Stitch + User's Stacked Download/Upload!)
        item {
            val rx = summary?.totals?.rx ?: 0L
            val tx = summary?.totals?.tx ?: 0L
            val byNet = summary?.totals?.byNet.orEmpty()
            val lans = summary?.lans.orEmpty()

            Surface(
                color = pal.card,
                shape = cardShape,
                border = BorderStroke(1.dp, pal.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Column 1 (RTL Right): Download stacked ABOVE Upload with rounded tray icons
                    Column(
                        modifier = Modifier.weight(1.12f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Download Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.dlColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = pal.dlColor, modifier = Modifier.size(19.dp))
                            }
                            Column {
                                Text(
                                    NetGlassApi.fmtBytesCompact(rx),
                                    color = pal.text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(if (ar) "تحميل" else "Download", color = pal.textDim, fontSize = 11.sp)
                            }
                        }

                        // Upload Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.ulColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, tint = pal.ulColor, modifier = Modifier.size(19.dp))
                            }
                            Column {
                                Text(
                                    NetGlassApi.fmtBytesCompact(tx),
                                    color = pal.text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(if (ar) "رفع" else "Upload", color = pal.textDim, fontSize = 11.sp)
                            }
                        }
                    }

                    // Column 2 (Center): Donut Ring
                    UsageDonutRing(rx = rx, tx = tx, sizeDp = 96.dp)

                    // Column 3 (RTL Left): Stacked Per-Network Split Pills (single-line values!)
                    Column(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        val netEntries = if (lans.isNotEmpty()) {
                            lans.take(3).map { ln ->
                                val v = byNet[ln.name]?.takeIf { it > 0L } ?: ln.total
                                Triple("net:${ln.name}", ln.shortLabel.ifEmpty { ln.name }, v)
                            }
                        } else {
                            byNet.entries.take(3).map { (k, v) -> Triple("net:$k", k, v) }
                        }
                        netEntries.forEach { (filterKey, label, bytes) ->
                            val isActive = ui.netFilter == filterKey
                            Surface(
                                color = if (isActive) pal.accent.copy(alpha = 0.18f) else pal.elev,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, if (isActive) pal.accent else pal.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.setNetFilter(if (isActive) "all" else filterKey) },
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                                    Text(
                                        label,
                                        color = if (isActive) pal.accent else pal.textDim,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        NetGlassApi.fmtBytesCompact(bytes),
                                        color = pal.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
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

        // Row 5: Devices Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(if (ar) "الأجهزة" else "Devices", color = pal.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Surface(color = pal.card, shape = RoundedCornerShape(99.dp), border = BorderStroke(1.dp, pal.cardBorder)) {
                    Text(
                        "${filteredDevices.size}",
                        color = pal.textDim,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }
        }

        // Device Rows
        items(filteredDevices, key = { it.mac }) { dev ->
            DeviceUsageRow(
                dev = dev,
                maxTotal = maxDevTotal,
                ar = ar,
                onClick = { vm.openDevice(dev) },
            )
        }
    }

    // Single Date Picker Dialog
    if (ui.showDatePicker) {
        val initialMillis = remember(ui.selectedDate, ui.summary?.today) {
            val d = runCatching { LocalDate.parse(ui.selectedDate.ifEmpty { ui.summary?.today.orEmpty() }) }
                .getOrElse { LocalDate.now() }
            d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { vm.setShowDatePicker(false) },
            confirmButton = {
                TextButton(onClick = {
                    val ms = state.selectedDateMillis
                    if (ms != null) {
                        val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        vm.setDate(d.format(DateTimeFormatter.ISO_LOCAL_DATE))
                    } else vm.setShowDatePicker(false)
                }) { Text(if (ar) "موافق" else "OK", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { vm.setShowDatePicker(false) }) { Text(if (ar) "إلغاء" else "Cancel") }
            },
        ) {
            DatePicker(state = state)
        }
    }

    // Custom Date Range Picker Dialog
    if (ui.showCustomRangePicker) {
        val state = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { vm.setShowCustomRangePicker(false) },
            confirmButton = {
                TextButton(onClick = {
                    val s = state.selectedStartDateMillis
                    val e = state.selectedEndDateMillis ?: s
                    if (s != null && e != null) {
                        val f = Instant.ofEpochMilli(s).atZone(ZoneOffset.UTC).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
                        val t = Instant.ofEpochMilli(e).atZone(ZoneOffset.UTC).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
                        vm.setCustomRange(f, t)
                    } else vm.setShowCustomRangePicker(false)
                }) { Text(if (ar) "تطبيق" else "Apply", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { vm.setShowCustomRangePicker(false) }) { Text(if (ar) "إلغاء" else "Cancel") }
            },
        ) {
            DateRangePicker(state = state, modifier = Modifier.height(420.dp))
        }
    }

    // Full Web-Parity Device Detail Sheet
    ui.selectedDevice?.let { dev ->
        DeviceDetailSheet(device = dev, ui = ui, vm = vm, onDismiss = { vm.openDevice(null) })
    }
}

private fun formatDateLabel(ui: MainUiState, ar: Boolean): String {
    if (ui.period == "custom") {
        val f = ui.customFrom.ifEmpty { ui.summary?.from.orEmpty() }
        val t = ui.customTo.ifEmpty { ui.summary?.to.orEmpty() }
        return NetGlassApi.ltr("$f  —  $t")
    }
    val dateStr = ui.selectedDate.ifEmpty { ui.summary?.date.orEmpty() }.ifEmpty { ui.summary?.today.orEmpty() }
    val d = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return dateStr
    val loc = if (ar) Locale("ar") else Locale.ENGLISH
    return when (ui.period) {
        "month" -> d.format(DateTimeFormatter.ofPattern("MMMM yyyy", loc))
        "week" -> {
            val start = d.minusDays(6)
            NetGlassApi.ltr("${start.format(DateTimeFormatter.ofPattern("MM/dd"))} — ${d.format(DateTimeFormatter.ofPattern("MM/dd"))}")
        }
        "quarter" -> if (ar) "آخر 90 يوماً" else "Last 90 Days"
        else -> {
            val prefix = if (dateStr == ui.summary?.today) (if (ar) "اليوم · " else "Today · ") else ""
            prefix + d.format(DateTimeFormatter.ofPattern("d MMM", loc))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceUsageRow(
    dev: DeviceItem,
    maxTotal: Long,
    ar: Boolean,
    onClick: () -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    val frac = (dev.total.toFloat() / maxTotal.toFloat()).coerceIn(0.02f, 1f)
    val dlShare = if (dev.total > 0) (dev.rx.toFloat() / dev.total.toFloat()).coerceIn(0f, 1f) else 1f

    Surface(
        color = pal.card,
        shape = RoundedCornerShape(pal.cardRadiusDp.dp),
        border = BorderStroke(1.dp, pal.cardBorder),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(pal.dlColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(deviceIconVector(dev.icon), contentDescription = null, tint = pal.accent, modifier = Modifier.size(22.dp))
                }
                if (dev.online) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .align(Alignment.BottomStart)
                            .clip(CircleShape)
                            .background(pal.green),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        dev.name,
                        color = pal.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        NetGlassApi.fmtBytesCompact(dev.total),
                        color = pal.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                // Chips: SSID, Random MAC, active rule chips, live speed
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (dev.currentSsid.isNotEmpty()) {
                        SmallChip(dev.currentSsid, pal.dlColor)
                    }
                    if (dev.isRandomMac) {
                        SmallChip(if (ar) "MAC عشوائي" else "Random MAC", pal.amber)
                    }
                    if (dev.mergedCount > 1) {
                        SmallChip(if (ar) "${dev.mergedCount} مدمج" else "${dev.mergedCount} merged", pal.accent)
                    }
                    dev.blocks.take(2).forEach { b ->
                        val lbl = when (b.type) {
                            "internet" -> if (ar) "محجوب" else "Blocked"
                            "speed" -> NetGlassApi.ltr("${NetGlassApi.fmtKbps(b.dlKbps)}")
                            "quota" -> NetGlassApi.ltr("${b.limitMb}M")
                            "schedule" -> if (ar) "مجدول" else "Sched"
                            "apps" -> if (ar) "تطبيقات" else "Apps"
                            else -> b.type
                        }
                        SmallChip(lbl, if (b.type == "internet") pal.danger else pal.accent)
                    }
                    if (dev.online && (dev.liveRxBps > 0 || dev.liveTxBps > 0)) {
                        SmallChip(NetGlassApi.ltr("↓ ${NetGlassApi.fmtSpeed(dev.liveRxBps)}"), pal.green)
                    }
                }

                // Dual-color DL/UL usage bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(pal.cardBorder.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp)),
                    ) {
                        Box(modifier = Modifier.weight(dlShare.coerceAtLeast(0.01f)).height(5.dp).background(pal.dlColor))
                        if (1f - dlShare > 0.01f) {
                            Box(modifier = Modifier.weight((1f - dlShare).coerceAtLeast(0.01f)).height(5.dp).background(pal.ulColor))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
