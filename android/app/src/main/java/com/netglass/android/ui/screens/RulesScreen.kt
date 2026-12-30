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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.AvailNet
import com.netglass.android.data.ControlRule
import com.netglass.android.data.DynamicRuleState
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.RandomMacGuardStatus
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.theme.LocalNetGlassPalette

@Composable
fun RulesScreen(ui: MainUiState, vm: MainViewModel) {
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val rules = ui.rules?.blocks.orEmpty()
    val dynMap = ui.rules?.dynamicState.orEmpty()
    var typeFilter by remember { mutableStateOf("all") }

    val filtered = remember(rules, typeFilter) {
        if (typeFilter == "all") rules
        else if (typeFilter == "block") rules.filter { it.type == "internet" || it.type == "apps" }
        else rules.filter { it.type == typeFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        item {
            Button(
                onClick = { vm.setShowAddRule(true) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(pal.cardRadiusDp.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.dlColor, contentColor = androidx.compose.ui.graphics.Color.White),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(
                    if (ar) "  إضافة قاعدة تحكم" else "  Add Control Rule",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                )
            }
        }

        item {
            RandomMacGuardCard(
                guard = ui.rules?.randomMacGuard ?: RandomMacGuardStatus(),
                availNets = ui.rules?.availNets.orEmpty(),
                ar = ar,
                onApply = { enabled, net -> vm.setRandomMacGuard(enabled, net) },
            )
        }

        // Quick type filter chips (matching Stitch Control Rules screen)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                listOf(
                    "all" to (if (ar) "الكل" else "All"),
                    "block" to (if (ar) "حظر" else "Block"),
                    "speed" to (if (ar) "سرعة" else "Speed"),
                    "quota" to (if (ar) "حصة" else "Quota"),
                    "schedule" to (if (ar) "جدول" else "Schedule"),
                ).forEach { (k, lbl) ->
                    val sel = typeFilter == k
                    FilterChip(
                        selected = sel,
                        onClick = { typeFilter = k },
                        label = { Text(lbl, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = pal.dlColor.copy(alpha = 0.22f),
                            selectedLabelColor = pal.accent,
                        ),
                    )
                }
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
                Surface(color = pal.card, shape = RoundedCornerShape(99.dp), border = BorderStroke(1.dp, pal.cardBorder)) {
                    Text(
                        "${filtered.size}",
                        color = pal.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    color = pal.card,
                    shape = RoundedCornerShape(pal.cardRadiusDp.dp),
                    border = BorderStroke(1.dp, pal.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (ar) "لا توجد قواعد تحكم حالياً — اضغط «إضافة قاعدة تحكم» لتطبيق قاعدة على جهاز أو عدة أجهزة."
                        else "No control rules yet — tap Add Control Rule to manage one or multiple devices.",
                        color = pal.textDim,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(22.dp),
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { rule ->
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
            onSubmit = { params -> vm.saveRule(params) { vm.setShowAddRule(false) } },
        )
    }
}

@Composable
private fun RandomMacGuardCard(
    guard: RandomMacGuardStatus,
    availNets: List<AvailNet>,
    ar: Boolean,
    onApply: (Boolean, String) -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    var selectedNet by remember(guard.network) { mutableStateOf(guard.network.ifEmpty { "all" }) }
    var pendingConfirm by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val affected = remember(guard.onlineRandomMacs, selectedNet) {
        if (selectedNet == "all") guard.onlineRandomMacs
        else guard.onlineRandomMacs.filter { it.network == selectedNet }
    }

    fun requestApply(nextEnabled: Boolean, nextNet: String) {
        if (nextEnabled) {
            val hits = if (nextNet == "all") guard.onlineRandomMacs else guard.onlineRandomMacs.filter { it.network == nextNet }
            if (hits.isNotEmpty()) {
                pendingConfirm = nextEnabled to nextNet
                return
            }
        }
        onApply(nextEnabled, nextNet)
    }

    Surface(
        color = pal.card,
        shape = RoundedCornerShape(pal.cardRadiusDp.dp),
        border = BorderStroke(1.dp, if (guard.enabled) pal.danger.copy(alpha = 0.55f) else pal.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        if (ar) "🎲 منع MAC العشوائي (طرد دائم من الواي فاي)" else "🎲 Block Randomized MACs (Wi-Fi Kick)",
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                    Text(
                        if (ar) "يرفض ويطرد تلقائياً أي جهاز بـ MAC عشوائي حتى يستخدم MAC الهاتف الحقيقي."
                        else "Rejects & kicks any Wi-Fi client using a Private/Randomized MAC until it switches to real MAC.",
                        color = pal.textDim,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }
                Switch(
                    checked = guard.enabled,
                    onCheckedChange = { checked -> requestApply(checked, selectedNet) },
                )
            }

            // Target network chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val netItems = buildList {
                    add("all" to (if (ar) "كل الشبكات" else "All Networks"))
                    availNets.forEach { n -> add(n.name to (n.label.ifEmpty { n.name })) }
                }
                netItems.forEach { (k, lbl) ->
                    val sel = selectedNet == k
                    FilterChip(
                        selected = sel,
                        onClick = {
                            selectedNet = k
                            if (guard.enabled) requestApply(true, k)
                        },
                        label = { Text(lbl, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = (if (guard.enabled) pal.danger else pal.dlColor).copy(alpha = 0.2f),
                            selectedLabelColor = if (guard.enabled) pal.danger else pal.accent,
                        ),
                    )
                }
            }

            // Live status badges
            if (guard.enabled || guard.kickedTotal > 0 || affected.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (guard.enabled) {
                        Surface(
                            color = pal.danger.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, pal.danger.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                if (guard.daemonRunning) (if (ar) "🛡️ حماية فورية نشطة" else "🛡️ Real-Time Guard")
                                else (if (ar) "🛡️ مفعّل" else "🛡️ Active"),
                                color = pal.danger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (guard.kickedTotal > 0) {
                        Surface(
                            color = pal.card,
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, pal.cardBorder),
                        ) {
                            Text(
                                if (ar) "🚫 مطرود: ${guard.kickedTotal}" else "🚫 Kicked: ${guard.kickedTotal}",
                                color = pal.textDim,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (affected.isNotEmpty()) {
                        Surface(
                            color = pal.amber.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, pal.amber.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                if (ar) "🎲 ${affected.size} عشوائي متصل الآن" else "🎲 ${affected.size} random online",
                                color = pal.amber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    pendingConfirm?.let { (nextEnabled, nextNet) ->
        val hits = if (nextNet == "all") guard.onlineRandomMacs else guard.onlineRandomMacs.filter { it.network == nextNet }
        val names = hits.take(4).joinToString(", ") { it.name.ifEmpty { it.mac.uppercase() } }
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = { Text(if (ar) "تأكيد طرد أجهزة MAC العشوائي" else "Confirm Randomized MAC Kick", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (ar) "يوجد حالياً ${hits.size} جهاز متصل بـ MAC عشوائي ($names). سيتم طردها من الواي فاي فوراً — هل تريد المتابعة؟"
                    else "${hits.size} device(s) currently connected with a randomized MAC ($names) will be kicked from Wi-Fi immediately. Continue?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingConfirm = null
                    onApply(nextEnabled, nextNet)
                }) {
                    Text(if (ar) "تفعيل وطرد" else "Enable & Kick", color = pal.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text(if (ar) "إلغاء" else "Cancel")
                }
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
    val (badgeLabel, badgeColor) = when (rule.type) {
        "internet" -> (if (ar) "حظر كامل" else "Full Block") to pal.danger
        "apps" -> (if (ar) "تطبيقات (${(rule.apps + rule.domains).size})" else "Apps (${(rule.apps + rule.domains).size})") to pal.amber
        "speed" -> NetGlassApi.ltr("${NetGlassApi.fmtKbps(rule.dlKbps)} / ${NetGlassApi.fmtKbps(rule.ulKbps)}") to pal.dlColor
        "quota" -> NetGlassApi.ltr("${String.format(java.util.Locale.US, "%.2f", rule.limitMb / 1024.0)} GB · ${rule.quotaPeriod}") to pal.ulColor
        "schedule" -> NetGlassApi.ltr("${rule.startTime}–${rule.endTime}") to pal.amber
        else -> rule.type to pal.accent
    }

    val devCountLabel = if (ar) "${rule.macs.size} جهاز" else "${rule.macs.size} dev"

    Surface(
        color = pal.card.copy(alpha = if (rule.enabled) 1f else 0.58f),
        shape = RoundedCornerShape(pal.cardRadiusDp.dp),
        border = BorderStroke(1.dp, pal.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        rule.label.ifEmpty { rule.macs.firstOrNull().orEmpty() },
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.4f)),
                        ) {
                            Text(badgeLabel, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                        Surface(
                            color = pal.elev,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(0.5.dp, pal.cardBorder),
                        ) {
                            Text(devCountLabel, color = pal.textDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                    }
                }
                Switch(checked = rule.enabled, onCheckedChange = { onToggle() })
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = pal.danger, modifier = Modifier.size(19.dp))
                }
            }

            if (rule.type == "quota" && dyn != null && dyn.limitBytes > 0) {
                LinearProgressIndicator(
                    progress = { (dyn.pct / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                    color = if (dyn.exceeded) pal.danger else pal.ulColor,
                    trackColor = pal.cardBorder,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (rule.enabled) pal.green else pal.textDim),
                    )
                    Text(
                        NetGlassApi.ltr("nftables"),
                        color = if (rule.enabled) pal.green else pal.textDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    if (rule.type == "quota" && dyn != null && dyn.limitBytes > 0)
                        NetGlassApi.ltr("${NetGlassApi.fmtBytesCompact(dyn.usedBytes)} / ${NetGlassApi.fmtBytesCompact(dyn.limitBytes)}")
                    else if (rule.network == "all") (if (ar) "كل الشبكات" else "All Networks")
                    else rule.network,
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
    var dlMbps by remember { mutableStateOf("4") }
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
                    FilterChip(selected = netFilter == "all", onClick = { netFilter = "all" }, label = { Text(if (ar) "الكل" else "All", fontSize = 11.sp) })
                    availNets.forEach { n ->
                        FilterChip(selected = netFilter == n.name, onClick = { netFilter = n.name }, label = { Text(n.shortLabel.ifEmpty { n.name }, fontSize = 11.sp) })
                    }
                }
                TextButton(onClick = { filtered.forEach { d -> if (!selectedMacs.contains(d.mac)) selectedMacs.add(d.mac) } }) {
                    Text(if (ar) "الكل" else "All", fontSize = 11.sp, color = pal.accent)
                }
                TextButton(onClick = { selectedMacs.clear() }) {
                    Text(if (ar) "مسح" else "Clear", fontSize = 11.sp, color = pal.textDim)
                }
            }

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
                                .clickable { if (isSel) selectedMacs.remove(d.mac) else selectedMacs.add(d.mac) }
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
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (d.online) pal.green else pal.textDim))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.name, color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(NetGlassApi.ltr(d.ips.firstOrNull().orEmpty().ifEmpty { d.mac.uppercase() }), color = pal.textDim, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(value = label, onValueChange = { label = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(if (ar) "اسم القاعدة (اختياري)" else "Rule Label (Optional)") })

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = targetNet == "all", onClick = { targetNet = "all" }, label = { Text(if (ar) "على كل الشبكات" else "All Networks", fontSize = 11.sp) })
                availNets.forEach { n ->
                    FilterChip(selected = targetNet == n.name, onClick = { targetNet = n.name }, label = { Text(n.shortLabel.ifEmpty { n.name }, fontSize = 11.sp) })
                }
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "internet" to (if (ar) "إنترنت" else "Internet"),
                    "apps" to (if (ar) "تطبيقات" else "Apps"),
                    "speed" to (if (ar) "سرعة" else "Speed"),
                    "quota" to (if (ar) "حصة" else "Quota"),
                    "schedule" to (if (ar) "وقت" else "Time"),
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
                            FilterChip(selected = sel, onClick = { if (sel) selectedApps.remove(app.id) else selectedApps.add(app.id) }, label = { Text(if (ar) app.ar else app.en, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = customDomains, onValueChange = { customDomains = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (ar) "مواقع مخصصة (reddit.com, ...)" else "Custom domains") }, singleLine = true)
                }
                "speed" -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dlMbps, onValueChange = { dlMbps = it }, modifier = Modifier.weight(1f), label = { Text("DL Mbps") }, singleLine = true)
                        OutlinedTextField(value = ulMbps, onValueChange = { ulMbps = it }, modifier = Modifier.weight(1f), label = { Text("UL Mbps") }, singleLine = true)
                    }
                }
                "quota" -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("day" to (if (ar) "يومي" else "Day"), "week" to (if (ar) "أسبوعي" else "Week"), "month" to (if (ar) "شهري" else "Month")).forEach { (k, lbl) ->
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
                        "apps" -> { p["apps"] = selectedApps.joinToString(","); p["domains"] = customDomains.trim() }
                        "speed" -> {
                            p["dl_kbps"] = ((dlMbps.toDoubleOrNull() ?: 0.0) * 1024).toInt().toString()
                            p["ul_kbps"] = ((ulMbps.toDoubleOrNull() ?: 0.0) * 1024).toInt().toString()
                        }
                        "quota" -> {
                            p["quota_period"] = quotaPeriod
                            p["limit_mb"] = (quotaMb.toIntOrNull() ?: 1024).toString()
                            p["on_exceed"] = onExceed
                            p["throttle_kbps"] = "512"
                        }
                        "schedule" -> { p["start_time"] = startTime.trim(); p["end_time"] = endTime.trim() }
                    }
                    onSubmit(p)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
            ) {
                Text(if (ar) "تطبيق القاعدة على ${selectedMacs.size} جهاز" else "Apply to ${selectedMacs.size} device(s)", fontWeight = FontWeight.Bold)
            }
        }
    }
}
