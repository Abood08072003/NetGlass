package com.netglass.android

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.BiometricLockHelper
import com.netglass.android.ui.MainTab
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.screens.LiveScreen
import com.netglass.android.ui.screens.NetworksScreen
import com.netglass.android.ui.screens.RulesScreen
import com.netglass.android.ui.screens.SettingsScreen
import com.netglass.android.ui.screens.UsageScreen
import com.netglass.android.ui.theme.AppIconManager
import com.netglass.android.ui.theme.LocalNetGlassPalette
import com.netglass.android.ui.theme.NetGlassTheme
import com.netglass.android.worker.AlertPollWorker
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private var lastEffectiveLight: Boolean = false
    private var lastBackgroundMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val ui by vm.ui.collectAsState()
            val layoutDir = if (ui.lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
            var unlocked by remember { mutableStateOf(!ui.biometricLock) }

            NetGlassTheme(
                themeId = ui.themeId,
                onEffectiveLightChanged = { isLight ->
                    lastEffectiveLight = isLight
                    vm.setEffectiveLight(isLight)
                },
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    if (ui.biometricLock && !unlocked && BiometricLockHelper.canAuthenticate(this)) {
                        LockScreen(
                            ar = ui.lang == "ar",
                            onUnlock = {
                                BiometricLockHelper.authenticate(
                                    this,
                                    ar = ui.lang == "ar",
                                    onSuccess = { unlocked = true },
                                    onError = {},
                                )
                            },
                        )
                        LaunchedEffect(Unit) {
                            BiometricLockHelper.authenticate(
                                this@MainActivity,
                                ar = ui.lang == "ar",
                                onSuccess = { unlocked = true },
                                onError = {},
                            )
                        }
                    } else {
                        NetGlassApp(vm = vm)
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundMs = System.currentTimeMillis()
        AppIconManager.syncLauncherIcon(this, lastEffectiveLight)
    }
}

@Composable
private fun LockScreen(ar: Boolean, onUnlock: () -> Unit) {
    val pal = LocalNetGlassPalette.current
    Box(
        modifier = Modifier.fillMaxSize().background(pal.bg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Image(
                painter = painterResource(if (pal.isLight) R.drawable.ic_brand_light else R.drawable.ic_brand_dark),
                contentDescription = "NetGlass",
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)),
            )
            Text(if (ar) "NetGlass مقفل" else "NetGlass Locked", color = pal.text, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(if (ar) "تحقق بالبصمة أو رمز القفل للمتابعة" else "Verify with biometrics or PIN to continue", color = pal.textDim, fontSize = 13.sp)
            Button(
                onClick = onUnlock,
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.accentText),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(if (ar) "  فتح التطبيق" else "  Unlock", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NetGlassApp(vm: MainViewModel) {
    val ui by vm.ui.collectAsState()
    val pal = LocalNetGlassPalette.current
    val ar = ui.lang == "ar"
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tabs = MainTab.entries
    val pagerState = rememberPagerState(initialPage = ui.tab.ordinal, pageCount = { tabs.size })

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully */ }

    val appContext = androidx.compose.ui.platform.LocalContext.current
    // Polite one-time notification permission prompt on Android 13+
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            vm.shouldPromptNotificationPermission() &&
            !AlertPollWorker.hasNotificationPermission(appContext)
        ) {
            vm.markNotificationPrompted()
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Sync HorizontalPager swipes -> ViewModel active tab
    LaunchedEffect(pagerState.currentPage) {
        val targetTab = tabs.getOrNull(pagerState.currentPage) ?: MainTab.USAGE
        if (ui.tab != targetTab) vm.setTab(targetTab)
    }

    // Sync external tab changes (like clicking wave Live pill) -> Pager
    LaunchedEffect(ui.tab) {
        if (pagerState.currentPage != ui.tab.ordinal) {
            pagerState.animateScrollToPage(ui.tab.ordinal)
        }
    }

    LaunchedEffect(ui.toast) {
        ui.toast?.let {
            snackbarHost.showSnackbar(it)
            vm.consumeToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(pal.bg)) {
        // Subtle radial aurora ambient wash ONLY for Glass Aurora / Glass Daylight themes
        if (pal.useGlowStyle) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pal.bgGlow1, pal.bg.copy(alpha = 0f)),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.9f,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.9f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pal.bgGlow2, pal.bg.copy(alpha = 0f)),
                        center = Offset(size.width * 0.12f, size.height * 0.42f),
                        radius = size.width * 0.85f,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.42f),
                    radius = size.width * 0.85f,
                )
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHost) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = pal.elev.copy(alpha = if (pal.useGlowStyle) 0.78f else 0.96f),
                        border = BorderStroke(0.5.dp, pal.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Start side (RTL right): Search icon + Refresh-Rate pill
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Surface(color = pal.card, shape = CircleShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.size(36.dp)) {
                                    IconButton(onClick = { vm.toggleSearchBar() }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = if (ui.showSearchBar) pal.accent else pal.text, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Surface(
                                    color = pal.card,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, pal.cardBorder),
                                    modifier = Modifier.clickable { vm.cycleRefreshRate() },
                                ) {
                                    Text(
                                        text = if (ui.refreshSec > 0) NetGlassApi.ltr("↻ ${ui.refreshSec}s") else if (ar) "إيقاف" else "Off",
                                        color = pal.text,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                }
                            }

                            // Center: Adaptive Brand Icon + Title + isolated live speed strip (hidden when Glass theme shows twin pills below)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Image(
                                        painter = painterResource(if (pal.isLight) R.drawable.ic_brand_light else R.drawable.ic_brand_dark),
                                        contentDescription = "NetGlass",
                                        modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
                                    )
                                    Text("NetGlass", color = pal.text, fontSize = 17.5.sp, fontWeight = FontWeight.ExtraBold)
                                    if (ui.usingRemote) {
                                        Surface(
                                            color = pal.accent.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(99.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.CloudDone,
                                                contentDescription = if (ar) "متصل عن بُعد" else "Remote",
                                                tint = pal.accent,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp).size(13.dp),
                                            )
                                        }
                                    }
                                }
                                if (!pal.useGlowStyle) {
                                    TopBarLiveSpeed(vm = vm)
                                }
                            }

                            // End side (RTL left): Alerts Bell + Wave Live Pill
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Surface(color = pal.card, shape = CircleShape, border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.size(36.dp)) {
                                    IconButton(onClick = { vm.openAlerts() }, modifier = Modifier.size(36.dp)) {
                                        BadgedBox(
                                            badge = {
                                                if (ui.unreadAlerts > 0) {
                                                    Badge(containerColor = pal.danger) {
                                                        Text("${ui.unreadAlerts}", fontSize = 9.sp)
                                                    }
                                                }
                                            },
                                        ) {
                                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = pal.text, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }

                                Surface(
                                    color = pal.ulGradEnd.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, pal.ulGradEnd.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(34.dp)
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(MainTab.LIVE.ordinal) }
                                        },
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 8.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val p1 = Path().apply {
                                            moveTo(0f, h * 0.78f)
                                            cubicTo(w * 0.2f, h * 0.78f, w * 0.3f, h * 0.15f, w * 0.5f, h * 0.48f)
                                            cubicTo(w * 0.7f, h * 0.8f, w * 0.8f, h * 0.1f, w, h * 0.72f)
                                        }
                                        val p2 = Path().apply {
                                            moveTo(0f, h * 0.85f)
                                            cubicTo(w * 0.3f, h * 0.5f, w * 0.5f, h * 0.7f, w * 0.75f, h * 0.4f)
                                            lineTo(w, h * 0.82f)
                                        }
                                        drawPath(p1, color = pal.accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                        drawPath(p2, color = pal.dlColor.copy(alpha = 0.85f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = ui.showSearchBar) {
                        Surface(color = pal.elev, border = BorderStroke(0.5.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedTextField(
                                    value = ui.searchQuery,
                                    onValueChange = { vm.setSearchQuery(it) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    placeholder = { Text(if (ar) "ابحث باسم الجهاز، IP، MAC أو الشبكة..." else "Search device, IP, MAC, SSID...", fontSize = 12.5.sp) },
                                )
                                IconButton(onClick = { vm.toggleSearchBar() }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = pal.textDim)
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = pal.elev.copy(alpha = if (pal.useGlowStyle) 0.90f else 1f)) {
                    val navItems = listOf(
                        Triple(MainTab.USAGE, Icons.Rounded.PieChart, if (ar) "الاستهلاك" else "Usage"),
                        Triple(MainTab.RULES, Icons.Rounded.Shield, if (ar) "التحكم" else "Control"),
                        Triple(MainTab.NETWORKS, Icons.Rounded.Wifi, if (ar) "الشبكات" else "Networks"),
                        Triple(MainTab.LIVE, Icons.Rounded.ShowChart, if (ar) "مباشر" else "Live"),
                        Triple(MainTab.SETTINGS, Icons.Rounded.Settings, if (ar) "الإعدادات" else "Settings"),
                    )
                    navItems.forEach { (tab, icon, label) ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == tab.ordinal,
                            onClick = { scope.launch { pagerState.animateScrollToPage(tab.ordinal) } },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = pal.accent,
                                selectedTextColor = pal.accent,
                                indicatorColor = pal.accent.copy(alpha = 0.16f),
                                unselectedIconColor = pal.textDim,
                                unselectedTextColor = pal.textDim,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            ) { page ->
                when (tabs[page]) {
                    MainTab.USAGE -> UsageScreen(ui, vm)
                    MainTab.RULES -> RulesScreen(ui, vm)
                    MainTab.NETWORKS -> NetworksScreen(ui, vm)
                    MainTab.LIVE -> LiveScreen(ui, vm)
                    MainTab.SETTINGS -> SettingsScreen(ui, vm)
                }
            }
        }
    }

    if (ui.showAlertsSheet) {
        ModalBottomSheet(
            onDismissRequest = { vm.closeAlerts() },
            containerColor = pal.elev,
            contentColor = pal.text,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (ar) "مركز التنبيهات" else "Alerts Center", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = pal.text)
                    TextButton(onClick = { vm.clearAlerts() }) { Text(if (ar) "مسح الكل" else "Clear All", color = pal.danger) }
                }
                if (ui.alerts.isEmpty()) {
                    Text(if (ar) "لا توجد تنبيهات حالياً" else "No alerts yet", color = pal.textDim, modifier = Modifier.padding(16.dp))
                } else {
                    ui.alerts.forEach { a ->
                        Surface(color = pal.card, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, pal.cardBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(a.name.ifEmpty { a.type }, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${a.type} • ${a.network} ${a.ssid}", color = pal.textDim, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBarLiveSpeed(vm: MainViewModel) {
    val speed by vm.liveSpeed.collectAsState()
    val pal = LocalNetGlassPalette.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.size(6.5.dp).clip(CircleShape).background(if (speed.connected) pal.green else pal.danger))
            Text("↓ ${NetGlassApi.fmtSpeed(speed.dlBps)}", color = pal.dlColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            Text("•", color = pal.textDim, fontSize = 10.sp)
            Text("↑ ${NetGlassApi.fmtSpeed(speed.ulBps)}", color = pal.ulColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}
