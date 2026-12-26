package com.netglass.android.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.R
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ssh.RouterInstaller
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.theme.AppThemeId
import com.netglass.android.ui.theme.LocalNetGlassPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(ui: MainUiState, vm: MainViewModel) {
    val context = LocalContext.current
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)
    var hostInput by remember(ui.routerHost) { mutableStateOf(ui.routerHost) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.setAlertsEnabled(true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 0. Adaptive Brand Card (shows live Dark B / Light C logo)
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(if (pal.isLight) R.drawable.ic_brand_light else R.drawable.ic_brand_dark),
                        contentDescription = "NetGlass",
                        modifier = Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(NetGlassApi.ltr("NetGlass v2.0.0"), color = pal.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                        Text(
                            if (ar) "أيقونة التطبيق تتبدّل تلقائياً بين الداكن (B) والفاتح (C) حسب المظهر عند الخروج من التطبيق."
                            else "App icon automatically switches between Dark (B) and Light (C) to match your active theme.",
                            color = pal.textDim,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
        }

        // 1. Router Connection Card
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ar) "الاتصال بالراوتر" else "Router Connection", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(if (ar) "عنوان IP للراوتر" else "Router Host / IP") },
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.setRouterHost(hostInput) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
                        ) { Text(if (ar) "حفظ" else "Save") }
                        OutlinedButton(onClick = { vm.testRouterConnection(hostInput) }, modifier = Modifier.weight(1f)) {
                            Text(if (ar) "اختبار الاتصال" else "Test")
                        }
                    }
                }
            }
        }

        // 2. 1-Tap SSH Install / Update NetGlass Engine & Web UI on Router
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (ar) "تثبيت / تحديث NetGlass على الراوتر (SSH)" else "Install / Update NetGlass on Router (SSH)",
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Text(
                        if (ar) "يثبّت أو يحدّث محرك NetGlass الخلفي وواجهة الويب مباشرة من GitHub على أي راوتر OpenWrt."
                        else "Installs or updates the NetGlass engine and optional web UI directly from GitHub onto any OpenWrt router.",
                        color = pal.textDim,
                        fontSize = 12.sp,
                    )
                    Button(
                        onClick = { vm.setShowInstaller(true) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
                    ) {
                        Text(if (ar) "تثبيت / تحديث محرك وواجهات NetGlass" else "Install / Update Engine & Web UI", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Appearance & Themes Switcher (Auto System default + all themes)
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ar) "المظهر والثيمات (تكيّف تلقائي + يدوي)" else "Appearance & Themes", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeId.entries.forEach { th ->
                            val isSel = ui.themeId == th
                            Surface(
                                color = if (isSel) pal.accent.copy(alpha = 0.16f) else pal.elev,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) pal.accent else pal.cardBorder),
                                modifier = Modifier.clickable { vm.setTheme(th) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(th.swatchBg, th.swatch1, th.swatch2).forEach { c ->
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                                    .border(0.5.dp, pal.cardBorder, CircleShape),
                                            )
                                        }
                                    }
                                    Text(if (ar) th.labelAr else th.labelEn, color = pal.text, fontSize = 11.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Android Notifications
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (ar) "إشعارات أندرويد للتنبيهات" else "Android Alert Notifications", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(if (ar) "فحص كل 15 دقيقة (حد استهلاك، جهاز جديد، جدول)" else "Polls every 15 min (quota, new device, schedule)", color = pal.textDim, fontSize = 11.5.sp)
                        }
                        Switch(
                            checked = ui.alertsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setAlertsEnabled(enable)
                                }
                            },
                        )
                    }
                    OutlinedButton(onClick = { vm.checkAlertsNow() }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (ar) "فحص التنبيهات وإرسال إشعار الآن" else "Check Alerts Now")
                    }
                }
            }
        }

        // 5. Storage + Export CSV + Preferences + Hide Router MACs + LuCI
        item {
            val st = ui.summary?.storage
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ar) "التخزين والتفضيلات" else "Storage & Preferences", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (st != null) {
                        Text(
                            NetGlassApi.ltr("${st.type.uppercase()} • ${NetGlassApi.fmtBytesCompact(st.availKb * 1024)} (${st.usePct}%)") + " ${if (ar) "متاح" else "free"}",
                            color = pal.textDim,
                            fontSize = 12.sp,
                        )
                        LinearProgressIndicator(
                            progress = { (st.usePct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                            color = if (st.usePct > 85) pal.danger else pal.accent,
                            trackColor = pal.cardBorder,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.flushStorage() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = pal.dlColor, contentColor = androidx.compose.ui.graphics.Color.White),
                        ) { Text(if (ar) "حفظ السجل الآن" else "Flush Now") }
                        OutlinedButton(
                            onClick = { vm.exportCsv(context) },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (ar) "تصدير CSV" else "Export CSV") }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "إخفاء عناوين الراوتر الداخلية" else "Hide Router Internal MACs", color = pal.text, fontSize = 13.sp)
                        Switch(checked = ui.hideRouterMacs, onCheckedChange = { vm.setHideRouterMacs(it) })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 3, 5, 10, 0).forEach { sec ->
                            FilterChip(
                                selected = ui.refreshSec == sec,
                                onClick = { vm.setRefreshSec(sec) },
                                label = { Text(if (sec > 0) NetGlassApi.ltr("${sec}s") else if (ar) "إيقاف" else "Off", fontSize = 11.sp) },
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.setLang(if (ar) "en" else "ar") },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (ar) "English" else "العربية") }
                        OutlinedButton(
                            onClick = {
                                val url = "http://${ui.routerHost}/cgi-bin/luci"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (ar) "فتح LuCI ↗" else "Open LuCI ↗") }
                    }
                }
            }
        }
    }

    if (ui.showInstallerSheet) {
        RouterInstallerSheet(
            defaultHost = ui.routerHost,
            ar = ar,
            onDismiss = { vm.setShowInstaller(false) },
            onInstalled = { vm.refreshAll() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouterInstallerSheet(
    defaultHost: String,
    ar: Boolean,
    onDismiss: () -> Unit,
    onInstalled: () -> Unit,
) {
    val pal = LocalNetGlassPalette.current
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf(defaultHost) }
    var port by remember { mutableStateOf("22") }
    var user by remember { mutableStateOf("root") }
    var password by remember { mutableStateOf("") }
    var privKey by remember { mutableStateOf("") }
    var includeWeb by remember { mutableStateOf(true) }
    var running by remember { mutableStateOf(false) }
    val logs = remember { mutableStateListOf<String>() }

    ModalBottomSheet(
        onDismissRequest = { if (!running) onDismiss() },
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
            Text(
                if (ar) "تثبيت / تحديث NetGlass على الراوتر" else "Install / Update NetGlass on Router",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = pal.text,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = host, onValueChange = { host = it }, modifier = Modifier.weight(2f), label = { Text("Host") }, singleLine = true)
                OutlinedTextField(value = port, onValueChange = { port = it }, modifier = Modifier.weight(1f), label = { Text("Port") }, singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = user, onValueChange = { user = it }, modifier = Modifier.weight(1f), label = { Text("User") }, singleLine = true)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.weight(1.5f),
                    label = { Text(if (ar) "كلمة المرور (أو فارغ)" else "Password (or empty)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
            }
            OutlinedTextField(
                value = privKey,
                onValueChange = { privKey = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp, max = 110.dp),
                label = { Text(if (ar) "أو مفتاح SSH خاص (اختياري)" else "Or SSH Private Key (optional)") },
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (ar) "تثبيت المحرك + واجهة الويب" else "Install Engine + Web UI", color = pal.text, fontSize = 13.sp)
                Switch(checked = includeWeb, onCheckedChange = { includeWeb = it })
            }

            Button(
                enabled = !running,
                onClick = {
                    running = true
                    logs.clear()
                    scope.launch {
                        val ok = RouterInstaller.installOrUpdate(
                            host = host,
                            port = port.toIntOrNull() ?: 22,
                            user = user,
                            password = password,
                            privateKeyPem = privKey,
                            includeWebUi = includeWeb,
                            onLog = { line -> logs.add(line) },
                        )
                        running = false
                        if (ok) onInstalled()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
            ) {
                Text(
                    if (running) (if (ar) "جاري التثبيت..." else "Installing...")
                    else (if (ar) "بدء التثبيت / التحديث" else "Start Install / Update"),
                    fontWeight = FontWeight.Bold,
                )
            }

            if (logs.isNotEmpty()) {
                Surface(
                    color = pal.bg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, pal.cardBorder),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(10.dp)) {
                        logs.forEach { ln ->
                            Text(ln, color = pal.textDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
