package com.netglass.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.DeviceItem
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.MainTab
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
    val listState = rememberLazyListState()

    // Pause background summary refresh while user is actively scrolling for 120 FPS smoothness
    LaunchedEffect(listState.isScrollInProgress) {
        vm.isUserScrolling = listState.isScrollInProgress
    }

    var showPeriodMenu by remember { mutableStateOf(false) }
    var showNetMenu by remember { mutableStateOf(false) }

    val periods = remember(ar) {
        listOf(
            "hour" to (if (ar) "آخر ساعة" else "Last Hour"),
            "day" to (if (ar) "اليوم" else "Today"),
            "week" to (if (ar) "7 أيام" else "7 Days"),
            "month" to (if (ar) "الشهر (يومي)" else "Month"),
            "quarter" to (if (ar) "3 أشهر" else "90 Days"),
            "custom" to (if (ar) "فترة مخصصة" else "Custom Range"),
            "nlbw_month" to (if (ar) "إجمالي الشهر" else "Month Total"),
        )
    }
    val currentPeriodLabel = periods.find { it.first == ui.period }?.second ?: ui.period

    val networkOptions = remember(summary?.lans, summary?.ssids, ar) {
        buildList {
            add("all" to (if (ar) "كل الشبكات" else "All Networks"))
            summary?.lans?.forEach { ln ->
                add("net:${ln.name}" to ln.shortLabel.ifEmpty { ln.name })
            }
            summary?.ssids?.forEach { ss ->
                add("ssid:${ss.ssid}" to "${ss.ssid} (${ss.band})")
            }
        }
    }
    val currentNetLabel = networkOptions.find { it.first == ui.netFilter }?.second ?: (if (ar) "كل الشبكات" else "All Networks")

    val allDevices = summary?.devices.orEmpty()
    val filteredDevices = remember(allDevices, ui.searchQuery, ui.deviceSort) {
        val q = ui.searchQuery.trim().lowercase()
        val matched = if (q.isEmpty()) allDevices
        else allDevices.filter { d ->
            "${d.name} ${d.hostname} ${d.mac} ${d.ips.joinToString(" ")} ${d.currentSsid} ${d.currentNet}"
                .lowercase()
                .contains(q)
        }
        when (ui.deviceSort) {
            "speed" -> matched.sortedByDescending { it.liveRxBps + it.liveTxBps }
            "online" -> matched.filter { it.online }.sortedByDescending { it.total }
            "limited" -> matched.filter { it.blocksCount > 0 }.sortedByDescending { it.total }
            else -> matched.sortedByDescending { it.total }
        }
    }
    val maxDevTotal = remember(filteredDevices) {
        filteredDevices.maxOfOrNull { it.total }?.coerceAtLeast(1L) ?: 1L
    }

    PullToRefreshBox(
        isRefreshing = ui.isRefreshing,
        onRefresh = { vm.pullToRefresh() },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            // Floating twin live-speed pills for Glass Aurora / Glass Daylight themes (matching Image 5!)
            if (pal.useGlowStyle) {
                item(key = "live_pills", contentType = "live_pills") {
                    LiveSpeedPillsRow(vm = vm)
                }
            }

            if (ui.error != null) {
                item(key = "error_banner", contentType = "banner") {
                    if (summary == null) {
                        // First-run global onboarding card for ANY OpenWrt router user
                        Surface(
                            color = pal.card,
                            shape = cardShape,
                            border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(pal.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Router, contentDescription = null, tint = pal.accent, modifier = Modifier.size(21.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (ar) "مرحباً بك في NetGlass" else "Welcome to NetGlass",
                                            color = pal.text,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                        )
                                        Text(
                                            if (ar) "تعذّر الوصول إلى ${NetGlassApi.ltr(ui.routerHost)}. اختر خطوة للبدء:"
                                            else "Could not reach ${ui.routerHost}. Choose a quick setup option:",
                                            color = pal.textDim,
                                            fontSize = 11.5.sp,
                                        )
                                    }
                                    IconButton(onClick = { vm.refreshAll() }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = pal.accent)
                                    }
                                }
                                Button(
                                    onClick = { vm.setShowInstaller(true) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
                                ) {
                                    Text(
                                        if (ar) "تثبيت محرك NetGlass على الراوتر (SSH)" else "Install NetGlass on Router (SSH)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { vm.setTab(MainTab.SETTINGS) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        if (ar) "  إعداد عنوان الراوتر أو Cloudflare عن بُعد" else "  Configure Router IP or Cloudflare Remote",
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    } else {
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
            }

            // Row 1: Dual Dropdown Filters with leading icons
            item(key = "filters", contentType = "filters") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = pal.card,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, pal.cardBorder),
                            modifier = Modifier.fillMaxWidth().clickable { showPeriodMenu = true },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.DateRange, contentDescription = null, tint = pal.textDim, modifier = Modifier.size(17.dp))
                                    Text(currentPeriodLabel, color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = pal.textDim, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(expanded = showPeriodMenu, onDismissRequest = { showPeriodMenu = false }) {
                            periods.forEach { (k, lbl) ->
                                DropdownMenuItem(
                                    text = { Text(lbl, fontWeight = if (ui.period == k) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = { showPeriodMenu = false; vm.setPeriod(k) },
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
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = pal.textDim, modifier = Modifier.size(17.dp))
                                    Text(currentNetLabel, color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = pal.textDim, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(expanded = showNetMenu, onDismissRequest = { showNetMenu = false }) {
                            networkOptions.forEach { (k, lbl) ->
                                DropdownMenuItem(
                                    text = { Text(lbl, fontWeight = if (ui.netFilter == k) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = { showNetMenu = false; vm.setNetFilter(k) },
                                )
                            }
                        }
                    }
                }
            }

            // Row 2: Date Navigator
            if (ui.period != "hour" && ui.period != "nlbw_month") {
                item(key = "date_nav", contentType = "date_nav") {
                    val dateLabel = remember(ui.period, ui.selectedDate, ui.customFrom, ui.customTo, summary?.date, summary?.today, ar) {
                        formatDateLabel(ui, ar)
                    }
                    val isAtToday = ui.period != "custom" && (ui.selectedDate.isEmpty() || ui.selectedDate == summary?.today)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(color = pal.card, shape = CircleShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.size(34.dp)) {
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
                                .clickable { if (ui.period == "custom") vm.setShowCustomRangePicker(true) else vm.setShowDatePicker(true) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(dateLabel, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Surface(color = pal.card, shape = CircleShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.size(34.dp)) {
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

            // Row 3: Stacked Bar Chart Card
            item(key = "chart", contentType = "chart") {
                Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(13.dp)) {
                        StackedUsageBarChart(points = summary?.timeline.orEmpty(), ar = ar)
                    }
                }
            }

            // Row 4: Compact Summary Strip (tight lineHeight, zero wasted padding)
            item(key = "summary", contentType = "summary") {
                val rx = summary?.totals?.rx ?: 0L
                val tx = summary?.totals?.tx ?: 0L
                val byNet = summary?.totals?.byNet.orEmpty()
                val lans = summary?.lans.orEmpty()
                val noPad = PlatformTextStyle(includeFontPadding = false)

                Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        // Right Column (RTL): Download stacked above Upload with tight typography
                        Column(
                            modifier = Modifier.weight(0.96f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = pal.dlColor, modifier = Modifier.size(19.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        NetGlassApi.fmtBytesCompact(rx),
                                        color = pal.text,
                                        style = TextStyle(fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, platformStyle = noPad),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Text(
                                        if (ar) "تحميل" else "Download",
                                        color = pal.textDim,
                                        style = TextStyle(fontSize = 10.5.sp, lineHeight = 13.sp, platformStyle = noPad),
                                        maxLines = 1,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, tint = pal.ulColor, modifier = Modifier.size(19.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        NetGlassApi.fmtBytesCompact(tx),
                                        color = pal.text,
                                        style = TextStyle(fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold, platformStyle = noPad),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Text(
                                        if (ar) "رفع" else "Upload",
                                        color = pal.textDim,
                                        style = TextStyle(fontSize = 10.5.sp, lineHeight = 13.sp, platformStyle = noPad),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        // Center Column: Compact Donut Ring (glows ONLY on Glass Aurora / Glass Daylight!)
                        UsageDonutRing(rx = rx, tx = tx, ar = ar, sizeDp = 94.dp)

                        // Left Column (RTL): Compact Network split pills
                        Column(
                            modifier = Modifier.weight(1.08f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            val netEntries = if (lans.isNotEmpty()) {
                                lans.take(3).map { ln ->
                                    val v = byNet[ln.name]?.takeIf { it > 0L } ?: ln.total
                                    Triple("net:${ln.name}", "${ln.shortLabel.ifEmpty { ln.name }} (${ln.name})", v)
                                }
                            } else {
                                byNet.entries.take(3).map { (k, v) -> Triple("net:$k", k, v) }
                            }
                            netEntries.forEachIndexed { idx, (filterKey, label, bytes) ->
                                val isActive = ui.netFilter == filterKey
                                Surface(
                                    color = if (isActive) pal.accent.copy(alpha = 0.16f) else pal.elev,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (isActive) pal.accent else pal.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { vm.setNetFilter(if (isActive) "all" else filterKey) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            Text(
                                                label,
                                                color = if (isActive) pal.accent else pal.textDim,
                                                style = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium, platformStyle = noPad),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                NetGlassApi.fmtBytesCompact(bytes),
                                                color = pal.text,
                                                style = TextStyle(fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, platformStyle = noPad),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(pal.cardBorder.copy(alpha = 0.35f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                if (idx == 0) Icons.Rounded.Devices else Icons.Rounded.Smartphone,
                                                contentDescription = null,
                                                tint = if (isActive) pal.accent else pal.textDim,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Row 5: Devices Header + Sort Chips
            item(key = "dev_header", contentType = "dev_header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (ar) "الأجهزة" else "Devices", color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Surface(color = pal.card, shape = RoundedCornerShape(99.dp), border = BorderStroke(1.dp, pal.cardBorder)) {
                                Text("${filteredDevices.size}", color = pal.textDim, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 1.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "usage" to (if (ar) "الأكثر استهلاكاً" else "Top Usage"),
                            "speed" to (if (ar) "الأسرع الآن" else "Fastest"),
                            "online" to (if (ar) "المتصلة فقط" else "Online"),
                            "limited" to (if (ar) "المقيّدة" else "Limited"),
                        ).forEach { (k, lbl) ->
                            val sel = ui.deviceSort == k
                            FilterChip(
                                selected = sel,
                                onClick = { vm.setDeviceSort(k) },
                                label = { Text(lbl, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = pal.dlColor.copy(alpha = 0.2f),
                                    selectedLabelColor = pal.accent,
                                ),
                            )
                        }
                    }
                }
            }

            // Device Rows with stable keys + contentType for 120 FPS recycling
            items(filteredDevices, key = { it.mac }, contentType = { "device_row" }) { dev ->
                DeviceUsageRow(
                    dev = dev,
                    maxTotal = maxDevTotal,
                    ar = ar,
                    onClick = { vm.openDevice(dev) },
                )
            }
        }
    }

    if (ui.showDatePicker) {
        val initialMillis = remember(ui.selectedDate, ui.summary?.today) {
            val d = runCatching { LocalDate.parse(ui.selectedDate.ifEmpty { ui.summary?.today.orEmpty() }) }.getOrElse { LocalDate.now() }
            d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { vm.setShowDatePicker(false) },
            confirmButton = {
                TextButton(onClick = {
                    val ms = state.selectedDateMillis
                    if (ms != null) vm.setDate(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE))
                    else vm.setShowDatePicker(false)
                }) { Text(if (ar) "موافق" else "OK", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { vm.setShowDatePicker(false) }) { Text(if (ar) "إلغاء" else "Cancel") } },
        ) { DatePicker(state = state) }
    }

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
            dismissButton = { TextButton(onClick = { vm.setShowCustomRangePicker(false) }) { Text(if (ar) "إلغاء" else "Cancel") } },
        ) { DateRangePicker(state = state, modifier = Modifier.height(420.dp)) }
    }

    ui.selectedDevice?.let { dev ->
        DeviceDetailSheet(device = dev, ui = ui, vm = vm, onDismiss = { vm.openDevice(null) })
    }
}

@Composable
private fun LiveSpeedPillsRow(vm: MainViewModel) {
    val speed by vm.liveSpeed.collectAsState()
    val pal = LocalNetGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = pal.accent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.42f)),
        ) {
            Text(
                NetGlassApi.ltr("↑ ${NetGlassApi.fmtSpeed(speed.ulBps)}"),
                color = pal.accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                maxLines = 1,
                softWrap = false,
            )
        }
        Surface(
            color = pal.green.copy(alpha = 0.14f),
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, pal.green.copy(alpha = 0.42f)),
        ) {
            Text(
                NetGlassApi.ltr("↓ ${NetGlassApi.fmtSpeed(speed.dlBps)}"),
                color = pal.green,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                maxLines = 1,
                softWrap = false,
            )
        }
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
        "week" -> NetGlassApi.ltr("${d.minusDays(6).format(DateTimeFormatter.ofPattern("MM/dd"))} — ${d.format(DateTimeFormatter.ofPattern("MM/dd"))}")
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
    val frac = (dev.total.toFloat() / maxTotal.toFloat()).coerceIn(0.03f, 1f)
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
                    Icon(deviceIconVector(dev.icon), contentDescription = null, tint = if (pal.useGlowStyle) pal.text else pal.accent, modifier = Modifier.size(22.dp))
                }
                if (dev.online) {
                    Box(modifier = Modifier.size(11.dp).align(Alignment.BottomStart).clip(CircleShape).background(pal.green))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(dev.name, color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(NetGlassApi.fmtBytesCompact(dev.total), color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 8.dp))
                }

                // Rich Image-5 style metadata chips: IP, Signal dBm, Band, SSID, Live Speed, Random MAC, Rules
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    dev.ips.firstOrNull()?.takeIf { it.isNotEmpty() }?.let { ip ->
                        SmallChip(NetGlassApi.ltr(ip), pal.textDim, mono = true)
                    }
                    if (dev.online && dev.signal != 0) {
                        SmallChip(NetGlassApi.ltr("${dev.signal} dBm"), pal.green)
                    }
                    if (dev.currentBand.isNotEmpty()) {
                        SmallChip(NetGlassApi.ltr(dev.currentBand), pal.pink)
                    }
                    if (dev.currentSsid.isNotEmpty()) {
                        SmallChip(dev.currentSsid, pal.accent)
                    }
                    if (dev.isRandomMac) {
                        SmallChip(if (ar) "MAC عشوائي" else "Random MAC", pal.amber)
                    }
                    if (dev.mergedCount > 1) {
                        SmallChip(if (ar) "${dev.mergedCount} مدمج" else "${dev.mergedCount} merged", pal.dlColor)
                    }
                    dev.blocks.take(2).forEach { b ->
                        val lbl = when (b.type) {
                            "internet" -> if (ar) "محجوب" else "Blocked"
                            "speed" -> NetGlassApi.ltr(NetGlassApi.fmtKbps(b.dlKbps))
                            "quota" -> NetGlassApi.ltr("${b.limitMb}M")
                            "schedule" -> if (ar) "مجدول" else "Sched"
                            "apps" -> if (ar) "تطبيقات" else "Apps"
                            else -> b.type
                        }
                        SmallChip(lbl, if (b.type == "internet") pal.danger else pal.ulColor)
                    }
                    if (dev.online && (dev.liveRxBps > 0 || dev.liveTxBps > 0)) {
                        SmallChip(NetGlassApi.ltr("↓ ${NetGlassApi.fmtSpeed(dev.liveRxBps)}"), pal.accent)
                    }
                }

                // Dual-color / Gradient usage bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(pal.cardBorder.copy(alpha = 0.45f)),
                ) {
                    if (pal.useGlowStyle) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Brush.horizontalGradient(listOf(pal.dlColor, pal.ulGradEnd))),
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(frac).height(5.dp).clip(RoundedCornerShape(99.dp))) {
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
}

@Composable
private fun SmallChip(text: String, color: Color, mono: Boolean = false) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.34f)),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.5.sp,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
