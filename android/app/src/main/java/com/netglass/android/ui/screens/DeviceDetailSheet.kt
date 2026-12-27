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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.DeviceItem
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.components.StackedUsageBarChart
import com.netglass.android.ui.theme.LocalNetGlassPalette

fun deviceIconVector(icon: String): ImageVector = when (icon) {
    "phone" -> Icons.Rounded.Smartphone
    "laptop" -> Icons.Rounded.Laptop
    "tv" -> Icons.Rounded.Tv
    "tablet" -> Icons.Rounded.Tablet
    "iot" -> Icons.Rounded.Sensors
    "router" -> Icons.Rounded.Router
    else -> Icons.Rounded.DevicesOther
}

private val DEVICE_ICON_OPTIONS = listOf(
    Triple("phone", "هاتف", "Phone"),
    Triple("laptop", "لابتوب", "Laptop"),
    Triple("tv", "تلفاز", "TV"),
    Triple("tablet", "تابلت", "Tablet"),
    Triple("iot", "ذكي", "IoT"),
    Triple("router", "راوتر", "Router"),
    Triple("device", "جهاز", "Device"),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceDetailSheet(
    device: DeviceItem,
    ui: MainUiState,
    vm: MainViewModel,
    onDismiss: () -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val detail = ui.deviceDetail
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)

    var showEditName by remember { mutableStateOf(false) }
    var editName by remember(device.mac, device.name) { mutableStateOf(device.alias.ifEmpty { device.name }) }
    var editIcon by remember(device.mac, device.icon) { mutableStateOf(device.icon.ifEmpty { "device" }) }

    var ctrlTab by remember { mutableStateOf("internet") } // internet | speed | quota | schedule
    var targetNet by remember { mutableStateOf("all") }
    var blockMode by remember { mutableStateOf("full") } // full | apps
    val selectedApps = remember { mutableStateListOf<String>() }
    var customDomains by remember { mutableStateOf("") }
    var dlMbps by remember { mutableStateOf("4") }
    var ulMbps by remember { mutableStateOf("1") }
    var quotaPeriod by remember { mutableStateOf("day") }
    var quotaMb by remember { mutableStateOf("2048") }
    var onExceed by remember { mutableStateOf("block") }
    var throttleKbps by remember { mutableStateOf("512") }
    var startTime by remember { mutableStateOf("23:00") }
    var endTime by remember { mutableStateOf("06:00") }
    var showMergePicker by remember { mutableStateOf(false) }

    val availNets = detail?.availNets ?: ui.rules?.availNets.orEmpty()
    val appCatalog = detail?.appCatalog ?: ui.rules?.appCatalog.orEmpty()
    val allOtherDevices = ui.summary?.devices.orEmpty().filter { it.mac != device.mac && !device.macs.contains(it.mac) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = pal.elev,
        contentColor = pal.text,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pal.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(deviceIconVector(device.icon), contentDescription = null, tint = pal.accent, modifier = Modifier.size(26.dp))
                    }
                    if (device.online) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .align(Alignment.BottomStart)
                                .clip(CircleShape)
                                .background(pal.green)
                                .padding(2.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(device.name, color = pal.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        IconButton(onClick = { showEditName = !showEditName }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        NetGlassApi.ltr(device.ips.firstOrNull().orEmpty().ifEmpty { "—" }),
                        color = pal.textDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                    Text(
                        NetGlassApi.ltr(device.mac.uppercase()),
                        color = pal.textDim.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                    )
                }
                if (device.online) {
                    IconButton(onClick = { vm.kickDevice(device.mac) }) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = pal.amber)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = pal.textDim)
                }
            }

            // Inline Rename + 7-Icon Picker
            if (showEditName) {
                Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (ar) "تعديل الاسم والأيقونة" else "Edit Name & Icon", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(if (ar) "اسم الجهاز" else "Device Name") },
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DEVICE_ICON_OPTIONS.forEach { (key, lblAr, lblEn) ->
                                FilterChip(
                                    selected = editIcon == key,
                                    onClick = { editIcon = key },
                                    leadingIcon = { Icon(deviceIconVector(key), contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(if (ar) lblAr else lblEn, fontSize = 11.sp) },
                                )
                            }
                        }
                        Button(
                            onClick = {
                                vm.renameDevice(device.mac, editName.trim(), editIcon)
                                showEditName = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
                        ) { Text(if (ar) "حفظ التغييرات" else "Save Changes", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            if (ui.isLoadingDeviceDetail && detail == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = pal.accent)
                }
            }

            // Per-device totals & hourly chart
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "استهلاك الجهاز" else "Device Usage", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(NetGlassApi.ltr("↓ ${NetGlassApi.fmtBytesCompact(detail?.totals?.rx ?: device.rx)}"), color = pal.dlColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(NetGlassApi.ltr("↑ ${NetGlassApi.fmtBytesCompact(detail?.totals?.tx ?: device.tx)}"), color = pal.ulColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (detail != null && detail.timeline.isNotEmpty()) {
                        StackedUsageBarChart(points = detail.timeline, chartHeight = 108.dp, ar = ar, showLegend = false)
                    } else {
                        Text(if (ar) "جاري تحميل المخطط..." else "Loading chart...", color = pal.textDim, fontSize = 12.sp)
                    }
                }
            }

            // SSID & Protocol Breakdown side-by-side / stacked
            if (detail != null && (detail.bySsid.isNotEmpty() || detail.protocols.isNotEmpty())) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // By Wi-Fi SSID
                    Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (ar) "حسب الواي فاي" else "By Wi-Fi", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            if (detail.bySsid.isEmpty()) {
                                Text("—", color = pal.textDim, fontSize = 11.sp)
                            } else {
                                detail.bySsid.take(4).forEach { s ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(s.ssid.ifEmpty { s.net }, color = pal.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text(NetGlassApi.fmtBytesCompact(s.total), color = pal.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    // By Protocol (layer7)
                    Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (ar) "البروتوكولات (L7)" else "Protocols (L7)", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            if (detail.protocols.isEmpty()) {
                                Text("—", color = pal.textDim, fontSize = 11.sp)
                            } else {
                                val topMax = (detail.protocols.maxOfOrNull { it.total } ?: 1L).coerceAtLeast(1L).toFloat()
                                detail.protocols.take(4).forEach { pr ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(pr.name, color = pal.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text(NetGlassApi.fmtBytesCompact(pr.total), color = pal.ulColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (pr.total.toFloat() / topMax).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp)),
                                            color = pal.ulColor,
                                            trackColor = pal.cardBorder,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full 4-Tab Device Control Panel
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.35f)), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ar) "التحكم في الجهاز" else "Device Control", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)

                    // 4 Sub-tabs: Block, Speed, Quota, Schedule
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.elev)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            "internet" to (if (ar) "حظر" else "Block"),
                            "speed" to (if (ar) "سرعة" else "Speed"),
                            "quota" to (if (ar) "حصة" else "Quota"),
                            "schedule" to (if (ar) "جدول" else "Schedule"),
                        ).forEach { (k, lbl) ->
                            val sel = ctrlTab == k
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) pal.accent.copy(alpha = 0.22f) else pal.elev)
                                    .clickable { ctrlTab = k }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lbl, color = if (sel) pal.accent else pal.textDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Target network selector chips
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = targetNet == "all", onClick = { targetNet = "all" }, label = { Text(if (ar) "كل الشبكات" else "All Nets", fontSize = 11.sp) })
                        availNets.forEach { n ->
                            FilterChip(selected = targetNet == n.name, onClick = { targetNet = n.name }, label = { Text(n.shortLabel.ifEmpty { n.name }, fontSize = 11.sp) })
                        }
                    }

                    when (ctrlTab) {
                        "internet" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = blockMode == "full", onClick = { blockMode = "full" }, label = { Text(if (ar) "حظر كامل" else "Full Block", fontSize = 11.5.sp) })
                                FilterChip(selected = blockMode == "apps", onClick = { blockMode = "apps" }, label = { Text(if (ar) "تطبيقات/مواقع" else "Apps/Domains", fontSize = 11.5.sp) })
                            }
                            if (blockMode == "apps") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    appCatalog.forEach { app ->
                                        val sel = selectedApps.contains(app.id)
                                        FilterChip(
                                            selected = sel,
                                            onClick = { if (sel) selectedApps.remove(app.id) else selectedApps.add(app.id) },
                                            label = { Text(if (ar) app.ar else app.en, fontSize = 11.sp) },
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customDomains,
                                    onValueChange = { customDomains = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { Text(if (ar) "مواقع مخصصة (مثال: tiktok.com)" else "Custom domains") },
                                )
                            }
                        }
                        "speed" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("1" to "1M", "2" to "2M", "4" to "4M", "8" to "8M", "15" to "15M").forEach { (v, lbl) ->
                                    FilterChip(
                                        selected = dlMbps == v,
                                        onClick = { dlMbps = v },
                                        label = { Text(NetGlassApi.ltr(lbl), fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = pal.accent.copy(alpha = 0.2f)),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = dlMbps, onValueChange = { dlMbps = it }, modifier = Modifier.weight(1f), label = { Text("DL Mbps") }, singleLine = true)
                                OutlinedTextField(value = ulMbps, onValueChange = { ulMbps = it }, modifier = Modifier.weight(1f), label = { Text("UL Mbps") }, singleLine = true)
                            }
                        }
                        "quota" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("day" to (if (ar) "يومي" else "Day"), "week" to (if (ar) "أسبوعي" else "Week"), "month" to (if (ar) "شهري" else "Month")).forEach { (k, lbl) ->
                                    FilterChip(selected = quotaPeriod == k, onClick = { quotaPeriod = k }, label = { Text(lbl, fontSize = 11.sp) })
                                }
                            }
                            OutlinedTextField(value = quotaMb, onValueChange = { quotaMb = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (ar) "الحد الأقصى (MB)" else "Limit (MB)") }, singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = onExceed == "block", onClick = { onExceed = "block" }, label = { Text(if (ar) "حجب عند التجاوز" else "Block on exceed", fontSize = 11.sp) })
                                FilterChip(selected = onExceed == "throttle", onClick = { onExceed = "throttle" }, label = { Text(if (ar) "تخفيض السرعة" else "Throttle", fontSize = 11.sp) })
                            }
                            if (onExceed == "throttle") {
                                OutlinedTextField(value = throttleKbps, onValueChange = { throttleKbps = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (ar) "السرعة المخفّضة (Kbps)" else "Throttle Kbps") }, singleLine = true)
                            }
                        }
                        "schedule" -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, modifier = Modifier.weight(1f), label = { Text(if (ar) "من (HH:MM)" else "From") }, singleLine = true)
                                OutlinedTextField(value = endTime, onValueChange = { endTime = it }, modifier = Modifier.weight(1f), label = { Text(if (ar) "إلى (HH:MM)" else "To") }, singleLine = true)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val type = if (ctrlTab == "internet" && blockMode == "apps") "apps" else ctrlTab
                            val p = mutableMapOf(
                                "macs" to device.macs.joinToString(","),
                                "label" to device.name,
                                "network" to targetNet,
                                "type" to type,
                                "enabled" to "1",
                            )
                            when (type) {
                                "apps" -> {
                                    p["apps"] = selectedApps.joinToString(",")
                                    p["domains"] = customDomains.trim()
                                }
                                "speed" -> {
                                    p["dl_kbps"] = ((dlMbps.toDoubleOrNull() ?: 0.0) * 1024).toInt().toString()
                                    p["ul_kbps"] = ((ulMbps.toDoubleOrNull() ?: 0.0) * 1024).toInt().toString()
                                }
                                "quota" -> {
                                    p["quota_period"] = quotaPeriod
                                    p["limit_mb"] = (quotaMb.toIntOrNull() ?: 1024).toString()
                                    p["on_exceed"] = onExceed
                                    p["throttle_kbps"] = (throttleKbps.toIntOrNull() ?: 512).toString()
                                }
                                "schedule" -> {
                                    p["start_time"] = startTime.trim()
                                    p["end_time"] = endTime.trim()
                                }
                            }
                            vm.saveRule(p)
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ctrlTab == "internet") pal.danger else pal.accent,
                            contentColor = if (ctrlTab == "internet") androidx.compose.ui.graphics.Color.White else pal.accentText,
                        ),
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (ar) "  تطبيق القاعدة على هذا الجهاز" else "  Apply Rule to Device", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Active Rules for This Device
            val devRules = detail?.rules.orEmpty()
            if (devRules.isNotEmpty()) {
                Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${if (ar) "القواعد النشطة للجهاز" else "Active Rules"} (${devRules.size})", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        devRules.forEach { r ->
                            val rDesc = when (r.type) {
                                "internet" -> if (ar) "حظر إنترنت كامل" else "Full Block"
                                "apps" -> (r.apps + r.domains).joinToString(", ")
                                "speed" -> NetGlassApi.ltr("${NetGlassApi.fmtKbps(r.dlKbps)} / ${NetGlassApi.fmtKbps(r.ulKbps)}")
                                "quota" -> NetGlassApi.ltr("${r.limitMb} MB / ${r.quotaPeriod}")
                                "schedule" -> NetGlassApi.ltr("${r.startTime}–${r.endTime}")
                                else -> r.type
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.elev)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rDesc, color = pal.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(if (r.network == "all") (if (ar) "كل الشبكات" else "All Nets") else r.network, color = pal.textDim, fontSize = 11.sp)
                                }
                                Switch(checked = r.enabled, onCheckedChange = { vm.toggleRule(r.id) })
                                IconButton(onClick = { vm.deleteRule(r.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = pal.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // MAC Addresses + Merge / Unmerge
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "عناوين MAC ودمج الأجهزة" else "MAC Addresses & Merge", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (allOtherDevices.isNotEmpty()) {
                            TextButton(onClick = { showMergePicker = !showMergePicker }) {
                                Icon(Icons.Rounded.MergeType, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                                Text(if (ar) " دمج جهاز" else " Merge", color = pal.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    val macList = detail?.macsDetail ?: device.macs.map {
                        com.netglass.android.data.MacDetailItem(it, device.isRandomMac, device.online, device.currentSsid, device.hostname)
                    }
                    macList.forEach { md ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.elev)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(NetGlassApi.ltr(md.mac.uppercase()), color = pal.text, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (md.random) Text(if (ar) "MAC عشوائي" else "Random MAC", color = pal.amber, fontSize = 11.sp)
                                    if (md.ssid.isNotEmpty()) Text(md.ssid, color = pal.textDim, fontSize = 11.sp)
                                }
                            }
                            if (macList.size > 1) {
                                OutlinedButton(
                                    onClick = { vm.unmergeDevice(md.mac, device.mac) },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(if (ar) " فصل" else " Unmerge", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    if (showMergePicker) {
                        Surface(
                            color = pal.elev,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, pal.cardBorder),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                        ) {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (ar) "اختر جهازاً لدمجه مع ${device.name}:" else "Select device to merge:", color = pal.textDim, fontSize = 11.sp, modifier = Modifier.padding(4.dp))
                                allOtherDevices.forEach { other ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                vm.mergeDevice(other.mac, device.mac)
                                                showMergePicker = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(other.name, color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text(NetGlassApi.ltr(other.mac.takeLast(8).uppercase()), color = pal.textDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
