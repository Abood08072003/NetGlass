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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.ControlRule
import com.netglass.android.data.DynamicRuleState
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.theme.LocalNetGlassPalette

@Composable
fun RulesScreen(ui: MainUiState, vm: MainViewModel) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val rules = ui.rules?.blocks.orEmpty()
    val dynMap = ui.rules?.dynamicState.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Button(
                onClick = { vm.setShowAddRule(true) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(pal.cardRadiusDp.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(
                    if (ar) "  إضافة قاعدة تحكم (متعددة الأجهزة)" else "  Add Control Rule (Multi-Device)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (ar) "قواعد التحكم النشطة" else "Active Control Rules",
                    color = pal.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                Surface(color = pal.elev, shape = RoundedCornerShape(99.dp)) {
                    Text(
                        "${rules.size}",
                        color = pal.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                    )
                }
            }
        }

        if (rules.isEmpty()) {
            item {
                Surface(
                    color = pal.card,
                    shape = RoundedCornerShape(pal.cardRadiusDp.dp),
                    border = BorderStroke(1.dp, pal.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (ar) "لا توجد قواعد تحكم حالياً — اضغط على الزر بالأعلى لإضافة قاعدة لجهاز أو عدة أجهزة دفعة واحدة."
                        else "No control rules yet — tap the button above to create a rule for one or multiple devices.",
                        color = pal.textDim,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(22.dp),
                    )
                }
            }
        } else {
            items(rules, key = { it.id }) { rule ->
                RuleCard(
                    rule = rule,
                    dyn = dynMap[rule.id],
                    ar = ar,
                    onToggle = { vm.toggleRule(rule.id) },
                    onDelete = { vm.deleteRule(rule.id) },
                )
            }
        }
    }

    if (ui.showAddRuleSheet) {
        AddMultiDeviceRuleSheet(
            ui = ui,
            ar = ar,
            onDismiss = { vm.setShowAddRule(false) },
            onSubmit = { params ->
                vm.saveRule(params) { vm.setShowAddRule(false) }
            },
        )
    }
}

@Composable
private fun RuleCard(
    rule: ControlRule,
    dyn: DynamicRuleState?,
    ar: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    val summary = when (rule.type) {
        "internet" -> if (ar) "حجب الإنترنت بالكامل" else "Full Internet Block"
        "apps" -> if (ar) "حجب تطبيقات: ${(rule.apps + rule.domains).joinToString(", ")}" else "Apps: ${(rule.apps + rule.domains).joinToString(", ")}"
        "speed" -> "↓ ${rule.dlKbps} Kbps  ↑ ${rule.ulKbps} Kbps"
        "quota" -> "${rule.limitMb} MB (${rule.quotaPeriod}) → ${rule.onExceed}"
        "schedule" -> "⏰ ${rule.startTime} → ${rule.endTime}"
        else -> rule.type
    }

    Surface(
        color = pal.card.copy(alpha = if (rule.enabled) 1f else 0.6f),
        shape = RoundedCornerShape(pal.cardRadiusDp.dp),
        border = BorderStroke(1.dp, pal.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rule.label.ifEmpty { rule.macs.firstOrNull().orEmpty() }, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(summary, color = pal.accent, fontSize = 12.sp)
                    Text(
                        "${rule.macs.size} MAC  •  ${if (rule.network == "all") (if (ar) "كل الشبكات" else "All Nets") else rule.network}",
                        color = pal.textDim,
                        fontSize = 11.sp,
                    )
                }
                Switch(checked = rule.enabled, onCheckedChange = { onToggle() })
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = pal.danger)
                }
            }
            if (rule.type == "quota" && dyn != null && dyn.limitBytes > 0) {
                LinearProgressIndicator(
                    progress = { (dyn.pct / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                    color = if (dyn.exceeded) pal.danger else pal.amber,
                    trackColor = pal.cardBorder,
                )
                Text(
                    "${NetGlassApi.fmtBytes(dyn.usedBytes)} / ${NetGlassApi.fmtBytes(dyn.limitBytes)} (${dyn.pct}%)",
                    color = pal.textDim,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMultiDeviceRuleSheet(
    ui: MainUiState,
    ar: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Map<String, String>) -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    val devices = ui.summary?.devices.orEmpty()
    val availNets = ui.rules?.availNets.orEmpty()
    val catalog = ui.rules?.appCatalog.orEmpty()

    var search by remember { mutableStateOf("") }
    var netFilter by remember { mutableStateOf("all") }
    var targetNet by remember { mutableStateOf("all") }
    var label by remember { mutableStateOf("") }
    var ruleType by remember { mutableStateOf("internet") }
    val selectedMacs = remember { mutableStateListOf<String>() }
    val selectedApps = remember { mutableStateListOf<String>() }
    var customDomains by remember { mutableStateOf("") }
    var dlMbps by remember { mutableStateOf("2") }
    var ulMbps by remember { mutableStateOf("1") }
    var quotaMb by remember { mutableStateOf("2048") }
    var quotaPeriod by remember { mutableStateOf("day") }
    var onExceed by remember { mutableStateOf("block") }
    var startTime by remember { mutableStateOf("23:00") }
    var endTime by remember { mutableStateOf("06:00") }

    val filtered = devices.filter { d ->
        val netOk = netFilter == "all" || d.currentNet == netFilter || d.networks.containsKey(netFilter)
        val q = search.trim().lowercase()
        val qOk = q.isEmpty() || "${d.name} ${d.mac} ${d.ips.joinToString(" ")}".lowercase().contains(q)
        netOk && qOk
    }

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
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (ar) "＋ إضافة قاعدة تحكم" else "＋ Add Control Rule", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = pal.text)
                Text("${if (ar) "محدد:" else "Selected:"} ${selectedMacs.size}", color = pal.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(if (ar) "بحث عن جهاز..." else "Search device...", fontSize = 12.sp) },
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = netFilter == "all",
                        onClick = { netFilter = "all" },
                        label = { Text(if (ar) "الكل" else "All", fontSize = 11.sp) },
                    )
                    availNets.forEach { n ->
                        FilterChip(
                            selected = netFilter == n.name,
                            onClick = { netFilter = n.name },
                            label = { Text(n.shortLabel.ifEmpty { n.name }, fontSize = 11.sp) },
                        )
                    }
                }
                TextButton(onClick = {
                    filtered.forEach { d -> if (!selectedMacs.contains(d.mac)) selectedMacs.add(d.mac) }
                }) { Text(if (ar) "الكل" else "All", fontSize = 11.sp, color = pal.accent) }
                TextButton(onClick = { selectedMacs.clear() }) {
                    Text(if (ar) "مسح" else "Clear", fontSize = 11.sp, color = pal.textDim)
                }
            }

            // Multi-select device list
            Surface(
                color = pal.card,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, pal.cardBorder),
                modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    filtered.forEach { d ->
                        val isSel = selectedMacs.contains(d.mac)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) pal.accent.copy(alpha = 0.16f) else pal.elev)
                                .clickable {
                                    if (isSel) selectedMacs.remove(d.mac) else selectedMacs.add(d.mac)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (isSel) pal.accent else pal.cardBorder),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSel) Icon(Icons.Rounded.Check, contentDescription = null, tint = pal.accentText, modifier = Modifier.size(14.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (d.online) pal.green else pal.textDim),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.name, color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(d.ips.firstOrNull().orEmpty().ifEmpty { d.mac.uppercase() }, color = pal.textDim, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(if (ar) "اسم القاعدة (اختياري)" else "Rule Label (Optional)") },
            )

            // Target network chips
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = targetNet == "all", onClick = { targetNet = "all" }, label = { Text(if (ar) "على كل الشبكات" else "All Networks", fontSize = 11.sp) })
                availNets.forEach { n ->
                    FilterChip(selected = targetNet == n.name, onClick = { targetNet = n.name }, label = { Text(n.shortLabel.ifEmpty { n.name }, fontSize = 11.sp) })
                }
            }

            // Rule Type selector
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "internet" to if (ar) "إنترنت" else "Internet",
                    "apps" to if (ar) "تطبيقات" else "Apps",
                    "speed" to if (ar) "سرعة" else "Speed",
                    "quota" to if (ar) "حصة" else "Quota",
                    "schedule" to if (ar) "وقت" else "Time",
                ).forEach { (k, lbl) ->
                    val sel = ruleType == k
                    FilterChip(
                        selected = sel,
                        onClick = { ruleType = k },
                        label = { Text(lbl, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = pal.accent.copy(alpha = 0.2f), selectedLabelColor = pal.accent),
                    )
                }
            }

            when (ruleType) {
                "apps" -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        catalog.forEach { app ->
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
                        label = { Text(if (ar) "مواقع مخصصة (reddit.com, ...)" else "Custom domains") },
                        singleLine = true,
                    )
                }
                "speed" -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dlMbps, onValueChange = { dlMbps = it }, modifier = Modifier.weight(1f), label = { Text("DL Mbps") }, singleLine = true)
                        OutlinedTextField(value = ulMbps, onValueChange = { ulMbps = it }, modifier = Modifier.weight(1f), label = { Text("UL Mbps") }, singleLine = true)
                    }
                }
                "quota" -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("day" to if (ar) "يومي" else "Day", "week" to if (ar) "أسبوعي" else "Week", "month" to if (ar) "شهري" else "Month").forEach { (k, lbl) ->
                            FilterChip(selected = quotaPeriod == k, onClick = { quotaPeriod = k }, label = { Text(lbl, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = quotaMb, onValueChange = { quotaMb = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (ar) "الحد (MB)" else "Limit (MB)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = onExceed == "block", onClick = { onExceed = "block" }, label = { Text(if (ar) "حجب" else "Block", fontSize = 11.sp) })
                        FilterChip(selected = onExceed == "throttle", onClick = { onExceed = "throttle" }, label = { Text(if (ar) "تخفيض سرعة" else "Throttle", fontSize = 11.sp) })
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
                enabled = selectedMacs.isNotEmpty(),
                onClick = {
                    val chosen = devices.filter { selectedMacs.contains(it.mac) }
                    val allMacs = chosen.flatMap { it.macs }.distinct()
                    val finalLabel = label.trim().ifEmpty {
                        if (chosen.size == 1) chosen.first().name
                        else if (ar) "${chosen.size} أجهزة (${chosen.take(2).joinToString("، ") { it.name }})"
                        else "${chosen.size} devices (${chosen.take(2).joinToString(", ") { it.name }})"
                    }
                    val p = mutableMapOf(
                        "new_rule" to "1",
                        "macs" to allMacs.joinToString(","),
                        "label" to finalLabel,
                        "network" to targetNet,
                        "type" to ruleType,
                        "enabled" to "1",
                    )
                    when (ruleType) {
                        "apps" -> {
                            p["apps"] = selectedApps.joinToString(",")
                            p["domains"] = customDomains.trim()
                        }
                        "speed" -> {
                            val dl = ((dlMbps.toDoubleOrNull() ?: 0.0) * 1024).toInt()
                            val ul = ((ulMbps.toDoubleOrNull() ?: 0.0) * 1024).toInt()
                            p["dl_kbps"] = dl.toString()
                            p["ul_kbps"] = ul.toString()
                        }
                        "quota" -> {
                            p["quota_period"] = quotaPeriod
                            p["limit_mb"] = (quotaMb.toIntOrNull() ?: 1024).toString()
                            p["on_exceed"] = onExceed
                            p["throttle_kbps"] = "512"
                        }
                        "schedule" -> {
                            p["start_time"] = startTime.trim()
                            p["end_time"] = endTime.trim()
                        }
                    }
                    onSubmit(p)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
            ) {
                Text(
                    if (ar) "تطبيق القاعدة على ${selectedMacs.size} جهاز" else "Apply to ${selectedMacs.size} device(s)",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
