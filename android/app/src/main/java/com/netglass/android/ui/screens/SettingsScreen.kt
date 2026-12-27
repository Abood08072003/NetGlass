package com.netglass.android.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.netglass.android.BuildConfig
import com.netglass.android.R
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ssh.RouterInstaller
import com.netglass.android.ui.BiometricLockHelper
import com.netglass.android.ui.MainUiState
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.theme.AppThemeId
import com.netglass.android.ui.theme.LocalNetGlassPalette
import com.netglass.android.worker.AlertPollWorker
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(ui: MainUiState, vm: MainViewModel) {
    val context = LocalContext.current
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val cardShape = RoundedCornerShape(pal.cardRadiusDp.dp)
    var hostInput by remember(ui.routerHost) { mutableStateOf(ui.routerHost) }
    var remoteUrlInput by remember(ui.remoteUrl) { mutableStateOf(ui.remoteUrl) }
    var apiTokenInput by remember(ui.apiToken) { mutableStateOf(ui.apiToken) }
    var cfIdInput by remember(ui.cfClientId) { mutableStateOf(ui.cfClientId) }
    var cfSecretInput by remember(ui.cfClientSecret) { mutableStateOf(ui.cfClientSecret) }
    var autoFallbackInput by remember(ui.autoRemoteFallback) { mutableStateOf(ui.autoRemoteFallback) }
    var notifGranted by remember { mutableStateOf(AlertPollWorker.hasNotificationPermission(context)) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = AlertPollWorker.hasNotificationPermission(context)
        if (granted) vm.setAlertsEnabled(true)
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(vm.buildBackupJson().toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrEmpty()) vm.restoreBackupJson(content)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 0. Clean Adaptive Brand Card (zero jargon!)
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(NetGlassApi.ltr("NetGlass v${BuildConfig.VERSION_NAME}"), color = pal.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                        Text(
                            if (ar) "مراقب الشبكة الذكي لراوترات OpenWrt · تتكيّف الأيقونة تلقائياً مع مظهر التطبيق."
                            else "Smart OpenWrt network monitor · App icon adapts automatically with your theme.",
                            color = pal.textDim,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
        }

        // 1. In-App Updates (GitHub Releases)
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "التحديثات (GitHub Releases)" else "App Updates", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(NetGlassApi.ltr("v${BuildConfig.VERSION_NAME}"), color = pal.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    val upd = ui.availableUpdate
                    if (upd != null && upd.hasUpdate) {
                        Text(
                            if (ar) "إصدار جديد متوفر: ${upd.tag}" else "New version available: ${upd.tag}",
                            color = pal.green,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        ui.updateProgress?.let { p ->
                            LinearProgressIndicator(
                                progress = { p },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                                color = pal.accent,
                                trackColor = pal.cardBorder,
                            )
                        }
                        Button(
                            enabled = ui.updateProgress == null,
                            onClick = { vm.downloadAndInstallUpdate(context, upd) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = pal.green, contentColor = Color.White),
                        ) { Text(if (ar) "تحميل وتثبيت ${upd.tag}" else "Download & Install ${upd.tag}", fontWeight = FontWeight.Bold) }
                    } else {
                        OutlinedButton(
                            enabled = !ui.checkingUpdate,
                            onClick = { vm.checkForUpdates() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                if (ui.checkingUpdate) (if (ar) "جاري التحقق..." else "Checking...")
                                else (if (ar) "التحقق من وجود تحديث" else "Check for Updates")
                            )
                        }
                    }
                }
            }
        }

        // 2. Appearance & Themes Switcher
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

        // 3. Notifications & Permissions Audit Card
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "الإشعارات والصلاحيات" else "Notifications & Permissions", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Surface(
                            color = (if (notifGranted) pal.green else pal.danger).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                if (notifGranted) (if (ar) "مسموح ✓" else "Allowed ✓") else (if (ar) "مطلوب إذن" else "Required"),
                                color = if (notifGranted) pal.green else pal.danger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (!notifGranted) {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    runCatching { context.startActivity(i) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = pal.danger, contentColor = Color.White),
                        ) { Text(if (ar) "منح صلاحية الإشعارات" else "Grant Notification Permission", fontWeight = FontWeight.Bold) }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (ar) "تنبيهات الأجهزة والحصة" else "Device & Quota Alerts", color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (ar) "مع زر «حظر فوري» مباشرة داخل الإشعار" else "With 1-tap Block Now action button", color = pal.textDim, fontSize = 11.sp)
                        }
                        Switch(checked = ui.alertsEnabled, onCheckedChange = { vm.setAlertsEnabled(it) })
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (ar) "إشعار السرعة المباشرة" else "Live Speed Notification", color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (ar) "عرض ↓ / ↑ بشكل دائم في شريط الإشعارات" else "Persistent download/upload speed bar", color = pal.textDim, fontSize = 11.sp)
                        }
                        Switch(
                            checked = ui.liveSpeedNotif,
                            onCheckedChange = { enable ->
                                if (enable && !AlertPollWorker.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setLiveSpeedNotif(enable)
                                }
                            },
                        )
                    }

                    OutlinedButton(onClick = { vm.checkAlertsNow() }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (ar) "فحص وإرسال إشعار تجريبي" else "Test Notification Now")
                    }
                }
            }
        }

        // 4. Security (Biometric Lock) & Backup/Restore
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ar) "الأمان والنسخ الاحتياطي" else "Security & Backup", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (ar) "قفل التطبيق بالبصمة" else "Biometric App Lock", color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (ar) "حماية قواعد الحظر والسرعة عند الفتح" else "Protect rules & settings on launch", color = pal.textDim, fontSize = 11.sp)
                        }
                        Switch(
                            checked = ui.biometricLock,
                            onCheckedChange = { enable ->
                                val act = context as? FragmentActivity
                                if (enable && act != null && BiometricLockHelper.canAuthenticate(act)) {
                                    BiometricLockHelper.authenticate(
                                        act, ar,
                                        onSuccess = { vm.setBiometricLock(true) },
                                        onError = {},
                                    )
                                } else {
                                    vm.setBiometricLock(enable)
                                }
                            },
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { backupLauncher.launch("netglass-backup.json") },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (ar) "نسخ الإعدادات" else "Backup JSON", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (ar) "استعادة نسخة" else "Restore JSON", fontSize = 12.sp) }
                    }
                }
            }
        }

        // 5. Router Connection Card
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

        // 5b. Remote Access & Security (Cloudflare Tunnel / Worker + API Token)
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (ar) "الوصول عن بُعد والحماية (Cloudflare)" else "Remote Access & Security (Cloudflare)",
                            color = pal.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        if (ui.usingRemote) {
                            Surface(color = pal.accent.copy(alpha = 0.16f), shape = RoundedCornerShape(99.dp)) {
                                Text(
                                    if (ar) "سحابي ☁️" else "Remote ☁️",
                                    color = pal.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        if (ar) "اربط رابط Cloudflare Tunnel أو Worker الخاص بك لإدارة الراوتر من خارج المنزل بأمان مع التبديل التلقائي."
                        else "Connect your own Cloudflare Tunnel or Worker URL to manage your router securely from anywhere with auto LAN/Remote fallback.",
                        color = pal.textDim,
                        fontSize = 11.5.sp,
                    )
                    OutlinedTextField(
                        value = remoteUrlInput,
                        onValueChange = { remoteUrlInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(if (ar) "رابط الوصول عن بُعد (اختياري)" else "Remote HTTPS URL (optional)") },
                        placeholder = { Text(NetGlassApi.ltr("https://netglass.example.com"), fontSize = 12.sp) },
                    )
                    OutlinedTextField(
                        value = apiTokenInput,
                        onValueChange = { apiTokenInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text(if (ar) "رمز الحماية API Token (اختياري)" else "API Token / Secret (optional)") },
                    )
                    OutlinedTextField(
                        value = cfIdInput,
                        onValueChange = { cfIdInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("CF-Access-Client-Id (${if (ar) "اختياري" else "optional"})") },
                    )
                    OutlinedTextField(
                        value = cfSecretInput,
                        onValueChange = { cfSecretInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("CF-Access-Client-Secret (${if (ar) "اختياري" else "optional"})") },
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (ar) "التبديل التلقائي (محلي ← عن بُعد)" else "Auto LAN → Remote Fallback",
                                color = pal.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                if (ar) "يجرّب الراوتر المحلي أولاً ثم يتحوّل للرابط السحابي عند الخروج"
                                else "Tries local LAN first, automatically switches to HTTPS when away",
                                color = pal.textDim,
                                fontSize = 11.sp,
                            )
                        }
                        Switch(checked = autoFallbackInput, onCheckedChange = { autoFallbackInput = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.saveRemoteConfig(
                                    remoteUrl = remoteUrlInput,
                                    apiToken = apiTokenInput,
                                    cfClientId = cfIdInput,
                                    cfClientSecret = cfSecretInput,
                                    autoFallback = autoFallbackInput,
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
                        ) { Text(if (ar) "حفظ" else "Save") }
                        OutlinedButton(
                            enabled = remoteUrlInput.trim().isNotEmpty(),
                            onClick = {
                                vm.testRemoteConnection(
                                    remoteUrl = remoteUrlInput,
                                    apiToken = apiTokenInput,
                                    cfClientId = cfIdInput,
                                    cfClientSecret = cfSecretInput,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (ar) "اختبار عن بُعد" else "Test Remote") }
                    }
                }
            }
        }

        // 6. 1-Tap SSH Install / Update NetGlass Engine on Router
        item {
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (ar) "تثبيت / تحديث NetGlass على الراوتر (SSH)" else "Install / Update NetGlass on Router (SSH)",
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Button(
                        onClick = { vm.setShowInstaller(true) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
                    ) { Text(if (ar) "تثبيت / تحديث محرك وواجهات NetGlass" else "Install / Update Engine & Web UI", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 7. Storage + CSV + Preferences + Hide Router MACs + LuCI
        item {
            val st = ui.summary?.storage
            Surface(color = pal.card, shape = cardShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ar) "التخزين والتفضيلات" else "Storage & Preferences", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (st != null) {
                        Text(
                            if (ar) "${st.type.uppercase()} • متاح ${NetGlassApi.fmtBytesCompact(st.availKb * 1024)} (مستخدم ${st.usePct}%)"
                            else NetGlassApi.ltr("${st.type.uppercase()} • ${NetGlassApi.fmtBytesCompact(st.availKb * 1024)} free (${st.usePct}% used)"),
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
                            colors = ButtonDefaults.buttonColors(containerColor = pal.dlColor, contentColor = Color.White),
                        ) { Text(if (ar) "حفظ السجل الآن" else "Flush Now") }
                        OutlinedButton(onClick = { vm.exportCsv(context) }, modifier = Modifier.weight(1f)) {
                            Text(if (ar) "تصدير CSV" else "Export CSV")
                        }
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
                        OutlinedButton(onClick = { vm.setLang(if (ar) "en" else "ar") }, modifier = Modifier.weight(1f)) {
                            Text(if (ar) "English" else "العربية")
                        }
                        OutlinedButton(
                            onClick = {
                                val raw = ui.routerHost.trim()
                                val url = if (raw.startsWith("http://") || raw.startsWith("https://")) "$raw/cgi-bin/luci" else "http://$raw/cgi-bin/luci"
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
            vm = vm,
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
    vm: MainViewModel,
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
    var installPackages by remember { mutableStateOf(false) }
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

            // Flash safety warning banner
            Surface(
                color = pal.amber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, pal.amber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (ar) "⚠️ لا تُعد تشغيل الراوتر أو تفصل الكهرباء أثناء التثبيت حتى تظهر رسالة النجاح وتتم مزامنة الفلاش (sync)."
                    else "⚠️ Do not reboot or unplug the router until installation finishes and flash sync completes.",
                    color = pal.amber,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }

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
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp, max = 100.dp),
                label = { Text(if (ar) "أو مفتاح SSH خاص (اختياري)" else "Or SSH Private Key (optional)") },
            )

            // Safe Update vs Full Install toggle
            Surface(
                color = pal.card,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, pal.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (ar) "تثبيت الحزم الناقصة (لأول مرة فقط)" else "Install Missing Packages (First Time)",
                                color = pal.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                if (installPackages) {
                                    if (ar) "يفحص apk/opkg ويثبّت الحزم الناقصة فقط ثم ينفّذ sync"
                                    else "Checks apk/opkg, installs missing packages only, then syncs"
                                } else {
                                    if (ar) "آمن وسريع: يحدّث ملفات NetGlass فقط (~100 KB) دون لمس حزم النظام"
                                    else "Safe & fast: updates NetGlass files only (~100 KB), zero apk writes"
                                },
                                color = if (installPackages) pal.amber else pal.green,
                                fontSize = 11.sp,
                            )
                        }
                        Switch(checked = installPackages, onCheckedChange = { installPackages = it }, enabled = !running)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "تضمين واجهة الويب (/www/netglass)" else "Include Web UI (/www/netglass)", color = pal.text, fontSize = 13.sp)
                        Switch(checked = includeWeb, onCheckedChange = { includeWeb = it }, enabled = !running)
                    }
                }
            }

            Button(
                enabled = !running,
                onClick = {
                    running = true
                    vm.isInstallerRunning = true
                    logs.clear()
                    scope.launch {
                        val ok = try {
                            RouterInstaller.installOrUpdate(
                                host = host,
                                port = port.toIntOrNull() ?: 22,
                                user = user,
                                password = password,
                                privateKeyPem = privKey,
                                includeWebUi = includeWeb,
                                installPackages = installPackages,
                                onLog = { line -> logs.add(line) },
                            )
                        } finally {
                            vm.isInstallerRunning = false
                            running = false
                        }
                        if (ok) onInstalled()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
            ) {
                Text(
                    if (running) (if (ar) "جاري التنفيذ (لا تغلق)..." else "Running (do not close)...")
                    else if (installPackages) (if (ar) "بدء التثبيت الكامل (مع الحزم)" else "Start Full Install")
                    else (if (ar) "تحديث ملفات NetGlass فقط (آمن)" else "Update NetGlass Files Only (Safe)"),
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
