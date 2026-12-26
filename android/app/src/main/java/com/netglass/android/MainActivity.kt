package com.netglass.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netglass.android.data.NetGlassApi
import com.netglass.android.ui.MainTab
import com.netglass.android.ui.MainViewModel
import com.netglass.android.ui.screens.LiveScreen
import com.netglass.android.ui.screens.NetworksScreen
import com.netglass.android.ui.screens.RulesScreen
import com.netglass.android.ui.screens.SettingsScreen
import com.netglass.android.ui.screens.UsageScreen
import com.netglass.android.ui.theme.LocalNetGlassPalette
import com.netglass.android.ui.theme.NetGlassTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val ui by vm.ui.collectAsState()
            val layoutDir = if (ui.lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

            NetGlassTheme(themeId = ui.themeId) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    NetGlassApp(vm = vm)
                }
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

    LaunchedEffect(ui.toast) {
        ui.toast?.let {
            snackbarHost.showSnackbar(it)
            vm.consumeToast()
        }
    }

    val dlBps = ui.live?.wanRxBps ?: ui.summary?.liveDlBps ?: 0L
    val ulBps = ui.live?.wanTxBps ?: ui.summary?.liveUlBps ?: 0L

    Scaffold(
        modifier = Modifier.fillMaxSize().background(pal.bg),
        containerColor = pal.bg,
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            Surface(
                color = pal.elev.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, pal.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = { vm.refreshAll() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = pal.accent)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("NetGlass", color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (ui.error == null) pal.green else pal.danger))
                            Text("↓ ${NetGlassApi.fmtSpeed(dlBps)}", color = pal.dlColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("•", color = pal.textDim, fontSize = 10.sp)
                            Text("↑ ${NetGlassApi.fmtSpeed(ulBps)}", color = pal.ulColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    IconButton(onClick = { vm.openAlerts() }) {
                        BadgedBox(
                            badge = {
                                if (ui.unreadAlerts > 0) {
                                    Badge(containerColor = pal.danger) {
                                        Text("${ui.unreadAlerts}", fontSize = 9.sp)
                                    }
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = pal.text)
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = pal.elev) {
                val navItems = listOf(
                    Triple(MainTab.USAGE, Icons.Rounded.PieChart, if (ar) "الاستهلاك" else "Usage"),
                    Triple(MainTab.RULES, Icons.Rounded.Shield, if (ar) "التحكم" else "Control"),
                    Triple(MainTab.NETWORKS, Icons.Rounded.Wifi, if (ar) "الشبكات" else "Networks"),
                    Triple(MainTab.LIVE, Icons.Rounded.ShowChart, if (ar) "مباشر" else "Live"),
                    Triple(MainTab.SETTINGS, Icons.Rounded.Settings, if (ar) "الإعدادات" else "Settings"),
                )
                navItems.forEach { (tab, icon, label) ->
                    NavigationBarItem(
                        selected = ui.tab == tab,
                        onClick = { vm.setTab(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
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
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (ui.tab) {
                MainTab.USAGE -> UsageScreen(ui, vm)
                MainTab.RULES -> RulesScreen(ui, vm)
                MainTab.NETWORKS -> NetworksScreen(ui)
                MainTab.LIVE -> LiveScreen(ui)
                MainTab.SETTINGS -> SettingsScreen(ui, vm)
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
                    TextButton(onClick = { vm.clearAlerts() }) {
                        Text(if (ar) "مسح الكل" else "Clear All", color = pal.danger)
                    }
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
