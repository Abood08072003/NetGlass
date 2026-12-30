package com.netglass.android.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netglass.android.BuildConfig
import com.netglass.android.data.AlertItem
import com.netglass.android.data.AppUpdater
import com.netglass.android.data.DeviceDetailResponse
import com.netglass.android.data.DeviceItem
import com.netglass.android.data.LiveResponse
import com.netglass.android.data.LiveSpeedState
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.NetGlassPrefs
import com.netglass.android.data.ReleaseInfo
import com.netglass.android.data.RulesResponse
import com.netglass.android.data.SummaryResponse
import com.netglass.android.data.WanPingItem
import com.netglass.android.service.LiveSpeedService
import com.netglass.android.ui.theme.AppThemeId
import com.netglass.android.widget.NetGlassWidgetProvider
import com.netglass.android.worker.AlertPollWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class MainTab { USAGE, RULES, NETWORKS, LIVE, SETTINGS }

data class MainUiState(
    val tab: MainTab = MainTab.USAGE,
    val period: String = "day",
    val netFilter: String = "all",
    val selectedDate: String = "",
    val customFrom: String = "",
    val customTo: String = "",
    val searchQuery: String = "",
    val showSearchBar: Boolean = false,
    val hideRouterMacs: Boolean = true,
    val deviceSort: String = "usage",
    val summary: SummaryResponse? = null,
    val live: LiveResponse? = null,
    val rules: RulesResponse? = null,
    val wanPings: List<WanPingItem> = emptyList(),
    val wanPingTarget: String = "8.8.8.8",
    val wanPingLoading: Boolean = false,
    val alerts: List<AlertItem> = emptyList(),
    val unreadAlerts: Int = 0,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val toast: String? = null,
    val themeId: AppThemeId = AppThemeId.AUTO_SYSTEM,
    val lang: String = "en",
    val routerHost: String = "192.168.1.1",
    val remoteUrl: String = "",
    val apiToken: String = "",
    val cfClientId: String = "",
    val cfClientSecret: String = "",
    val autoRemoteFallback: Boolean = true,
    val usingRemote: Boolean = false,
    val refreshSec: Int = 3,
    val alertsEnabled: Boolean = true,
    val liveSpeedNotif: Boolean = false,
    val biometricLock: Boolean = false,
    val selectedDevice: DeviceItem? = null,
    val deviceDetail: DeviceDetailResponse? = null,
    val isLoadingDeviceDetail: Boolean = false,
    val showAddRuleSheet: Boolean = false,
    val showAlertsSheet: Boolean = false,
    val showInstallerSheet: Boolean = false,
    val showDatePicker: Boolean = false,
    val showCustomRangePicker: Boolean = false,
    val checkingUpdate: Boolean = false,
    val availableUpdate: ReleaseInfo? = null,
    val updateProgress: Float? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = NetGlassPrefs(application)
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    private val _ui = MutableStateFlow(
        MainUiState(
            themeId = AppThemeId.fromId(prefs.themeId),
            lang = prefs.lang,
            routerHost = prefs.routerHost,
            remoteUrl = prefs.remoteUrl,
            apiToken = prefs.apiToken,
            cfClientId = prefs.cfClientId,
            cfClientSecret = prefs.cfClientSecret,
            autoRemoteFallback = prefs.autoRemoteFallback,
            refreshSec = prefs.refreshSec,
            alertsEnabled = prefs.alertsEnabled,
            liveSpeedNotif = prefs.liveSpeedNotif,
            biometricLock = prefs.biometricLock,
            hideRouterMacs = prefs.hideRouterMacs,
            deviceSort = prefs.deviceSort,
        )
    )
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    // Isolated flow for 3s live speed ticks so scrolling lists never recompose
    private val _liveSpeed = MutableStateFlow(LiveSpeedState())
    val liveSpeed: StateFlow<LiveSpeedState> = _liveSpeed.asStateFlow()

    @Volatile
    var isUserScrolling: Boolean = false

    @Volatile
    var isInstallerRunning: Boolean = false

    private var pollJob: Job? = null
    private var tickCount = 0

    init {
        prefs.syncApiConfig()
        AlertPollWorker.schedule(application, prefs.alertsEnabled)
        if (prefs.liveSpeedNotif && AlertPollWorker.hasNotificationPermission(application)) {
            runCatching { LiveSpeedService.start(application) }
        }
        refreshAll()
        restartPolling()
    }

    private fun tr(ar: String, en: String): String = if (_ui.value.lang == "ar") ar else en

    private fun effectiveToday(): LocalDate {
        val t = _ui.value.summary?.today.orEmpty()
        return runCatching { LocalDate.parse(t, dateFmt) }.getOrElse { LocalDate.now() }
    }

    private fun effectiveDate(): LocalDate {
        val cur = _ui.value.selectedDate
        if (cur.isNotEmpty()) {
            return runCatching { LocalDate.parse(cur, dateFmt) }.getOrElse { effectiveToday() }
        }
        return effectiveToday()
    }

    fun shouldPromptNotificationPermission(): Boolean = !prefs.notifPrompted
    fun markNotificationPrompted() { prefs.notifPrompted = true }

    fun setEffectiveLight(isLight: Boolean) {
        if (prefs.lastEffectiveLight != isLight) {
            prefs.lastEffectiveLight = isLight
            NetGlassWidgetProvider.triggerRefresh(getApplication())
        }
    }

    fun setTab(tab: MainTab) {
        if (_ui.value.tab == tab) return
        _ui.update { it.copy(tab = tab) }
        when (tab) {
            MainTab.RULES -> if (_ui.value.rules == null) loadRules()
            MainTab.NETWORKS -> {
                if (_ui.value.summary == null) loadSummary()
                loadWanPing()
            }
            MainTab.LIVE -> {
                loadLive(includeFullList = true)
                loadWanPing()
            }
            else -> if (_ui.value.summary == null) loadSummary()
        }
    }

    fun setPeriod(period: String) {
        if (period == "custom") {
            val t = effectiveToday()
            val curFrom = _ui.value.customFrom.ifEmpty { t.minusDays(6).format(dateFmt) }
            val curTo = _ui.value.customTo.ifEmpty { t.format(dateFmt) }
            _ui.update {
                it.copy(period = "custom", customFrom = curFrom, customTo = curTo, showCustomRangePicker = true)
            }
            return
        }
        _ui.update { it.copy(period = period) }
        loadSummary()
    }

    fun setDate(dateStr: String) {
        _ui.update { it.copy(selectedDate = dateStr, showDatePicker = false) }
        loadSummary()
    }

    fun setCustomRange(fromStr: String, toStr: String) {
        val (f, t) = if (fromStr <= toStr) fromStr to toStr else toStr to fromStr
        _ui.update { it.copy(period = "custom", customFrom = f, customTo = t, showCustomRangePicker = false) }
        loadSummary()
    }

    fun shiftDate(delta: Int) {
        val today = effectiveToday()
        val cur = effectiveDate()
        val next = when (_ui.value.period) {
            "week" -> cur.plusDays(delta * 7L)
            "month" -> cur.plusMonths(delta.toLong())
            "quarter" -> cur.plusDays(delta * 90L)
            else -> cur.plusDays(delta.toLong())
        }
        val clamped = if (next.isAfter(today)) today else next
        _ui.update { it.copy(selectedDate = clamped.format(dateFmt)) }
        loadSummary()
    }

    fun setShowDatePicker(show: Boolean) = _ui.update { it.copy(showDatePicker = show) }
    fun setShowCustomRangePicker(show: Boolean) = _ui.update { it.copy(showCustomRangePicker = show) }

    fun setNetFilter(net: String) {
        _ui.update { it.copy(netFilter = net) }
        loadSummary()
    }

    fun setDeviceSort(sort: String) {
        prefs.deviceSort = sort
        _ui.update { it.copy(deviceSort = sort) }
    }

    fun toggleSearchBar() {
        _ui.update {
            val next = !it.showSearchBar
            it.copy(showSearchBar = next, searchQuery = if (next) it.searchQuery else "")
        }
    }

    fun setSearchQuery(q: String) = _ui.update { it.copy(searchQuery = q) }

    fun setHideRouterMacs(hide: Boolean) {
        prefs.hideRouterMacs = hide
        _ui.update { it.copy(hideRouterMacs = hide) }
        loadSummary()
    }

    fun setTheme(themeId: AppThemeId) {
        prefs.themeId = themeId.id
        _ui.update { it.copy(themeId = themeId) }
    }

    fun setLang(lang: String) {
        prefs.lang = lang
        _ui.update { it.copy(lang = lang) }
    }

    fun setBiometricLock(enabled: Boolean) {
        prefs.biometricLock = enabled
        _ui.update { it.copy(biometricLock = enabled) }
        showToast(if (enabled) tr("تم تفعيل القفل بالبصمة", "Biometric lock enabled") else tr("تم إيقاف القفل بالبصمة", "Biometric lock disabled"))
    }

    fun setLiveSpeedNotif(enabled: Boolean) {
        prefs.liveSpeedNotif = enabled
        _ui.update { it.copy(liveSpeedNotif = enabled) }
        val app = getApplication<Application>()
        if (enabled) {
            runCatching { LiveSpeedService.start(app) }
            showToast(tr("تم تشغيل إشعار السرعة المباشرة", "Live speed notification started"))
        } else {
            runCatching { LiveSpeedService.stop(app) }
            showToast(tr("تم إيقاف إشعار السرعة المباشرة", "Live speed notification stopped"))
        }
    }

    fun setRouterHost(host: String) {
        val clean = host.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        if (clean.isEmpty()) return
        prefs.routerHost = clean
        _ui.update { it.copy(routerHost = clean, error = null) }
        refreshAll()
        NetGlassWidgetProvider.triggerRefresh(getApplication())
        showToast(tr("تم حفظ عنوان الراوتر", "Router host saved"))
    }

    fun testRouterConnection(host: String) {
        val clean = host.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        viewModelScope.launch {
            val (ok, detail) = NetGlassApi.testDirectEndpoint(
                target = clean,
                token = _ui.value.apiToken,
                cfId = _ui.value.cfClientId,
                cfSecret = _ui.value.cfClientSecret,
            )
            showToast(
                if (ok) tr("تم الاتصال بالراوتر بنجاح ✓", "Connected to router ✓")
                else tr("تعذّر الاتصال بـ $clean ($detail)", "Could not reach $clean ($detail)")
            )
        }
    }

    fun saveRemoteConfig(
        remoteUrl: String,
        apiToken: String,
        cfClientId: String,
        cfClientSecret: String,
        autoFallback: Boolean,
    ) {
        val cleanUrl = remoteUrl.trim().trimEnd('/')
        prefs.remoteUrl = cleanUrl
        prefs.apiToken = apiToken.trim()
        prefs.cfClientId = cfClientId.trim()
        prefs.cfClientSecret = cfClientSecret.trim()
        prefs.autoRemoteFallback = autoFallback
        prefs.syncApiConfig()
        _ui.update {
            it.copy(
                remoteUrl = cleanUrl,
                apiToken = apiToken.trim(),
                cfClientId = cfClientId.trim(),
                cfClientSecret = cfClientSecret.trim(),
                autoRemoteFallback = autoFallback,
                error = null,
            )
        }
        refreshAll()
        NetGlassWidgetProvider.triggerRefresh(getApplication())
        showToast(tr("تم حفظ إعدادات الوصول عن بُعد والحماية ✓", "Remote access & security settings saved ✓"))
    }

    fun testRemoteConnection(
        remoteUrl: String,
        apiToken: String,
        cfClientId: String,
        cfClientSecret: String,
    ) {
        viewModelScope.launch {
            val (ok, detail) = NetGlassApi.testDirectEndpoint(
                target = remoteUrl,
                token = apiToken,
                cfId = cfClientId,
                cfSecret = cfClientSecret,
            )
            showToast(
                if (ok) tr("نجح الاتصال السحابي عن بُعد ✓", "Remote HTTPS connection succeeded ✓")
                else tr("فشل الاتصال عن بُعد: $detail", "Remote connection failed: $detail")
            )
        }
    }

    fun cycleRefreshRate() {
        val order = listOf(1, 3, 5, 10, 0)
        val idx = order.indexOf(_ui.value.refreshSec)
        val next = order[(idx + 1) % order.size]
        setRefreshSec(next)
        showToast(if (next > 0) tr("التحديث التلقائي: كل ${next}s", "Auto-refresh: ${next}s") else tr("تم إيقاف التحديث التلقائي", "Auto-refresh paused"))
    }

    fun setRefreshSec(sec: Int) {
        prefs.refreshSec = sec
        _ui.update { it.copy(refreshSec = sec) }
        restartPolling()
    }

    fun setAlertsEnabled(enabled: Boolean) {
        prefs.alertsEnabled = enabled
        _ui.update { it.copy(alertsEnabled = enabled) }
        AlertPollWorker.schedule(getApplication(), enabled)
        showToast(if (enabled) tr("تم تفعيل إشعارات التنبيهات", "Notifications enabled") else tr("تم إيقاف الإشعارات", "Notifications disabled"))
    }

    fun sendTestAlertNotification() {
        val ar = _ui.value.lang == "ar"
        val msg = if (ar) "تنبيه تجريبي: الإشعارات تعمل بشكل سليم ✓" else "Test alert: Notifications are working ✓"
        AlertPollWorker.postAlertNotification(
            context = getApplication(),
            notifId = 4288,
            title = "NetGlass",
            message = msg,
        )
        showToast(tr("تم إرسال إشعار تجريبي", "Test notification sent"))
    }

    fun checkAlertsNow() {
        viewModelScope.launch {
            try {
                val resp = NetGlassApi.getAlerts(_ui.value.routerHost)
                _ui.update { it.copy(alerts = resp.alerts, unreadAlerts = resp.unread) }
                if (resp.alerts.isNotEmpty()) {
                    val last = resp.alerts.first()
                    AlertPollWorker.postNotifications(
                        getApplication(),
                        resp.unread.coerceAtLeast(1),
                        last.name.ifEmpty { last.type },
                        mac = last.mac,
                    )
                    showToast(tr("تم إرسال إشعار بأحدث تنبيه", "Notification sent"))
                } else {
                    sendTestAlertNotification()
                }
            } catch (e: Exception) {
                showToast(e.message ?: "Error")
            }
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _ui.update { it.copy(checkingUpdate = true) }
            try {
                val info = AppUpdater.checkLatest(BuildConfig.VERSION_NAME)
                _ui.update { it.copy(checkingUpdate = false, availableUpdate = info) }
                showToast(
                    if (info.hasUpdate) tr("يتوفر تحديث جديد: ${info.tag}", "New update available: ${info.tag}")
                    else tr("أنت على أحدث إصدار (${BuildConfig.VERSION_NAME})", "You are on the latest version")
                )
            } catch (e: Exception) {
                _ui.update { it.copy(checkingUpdate = false) }
                showToast(tr("تعذّر التحقق من التحديثات", "Failed to check updates"))
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context, release: ReleaseInfo) {
        viewModelScope.launch {
            _ui.update { it.copy(updateProgress = 0.01f) }
            try {
                AppUpdater.downloadAndInstall(context, release) { p ->
                    _ui.update { it.copy(updateProgress = p) }
                }
                _ui.update { it.copy(updateProgress = null) }
            } catch (e: Exception) {
                _ui.update { it.copy(updateProgress = null) }
                showToast(e.message ?: tr("فشل تحميل التحديث", "Update download failed"))
            }
        }
    }

    fun openDevice(device: DeviceItem?) {
        _ui.update { it.copy(selectedDevice = device, deviceDetail = null, isLoadingDeviceDetail = device != null) }
        if (device != null) loadDeviceDetail(device.mac)
    }

    fun loadDeviceDetail(mac: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoadingDeviceDetail = true) }
            try {
                val st = _ui.value
                val d = NetGlassApi.getDevice(
                    host = st.routerHost,
                    mac = mac,
                    period = st.period,
                    date = st.selectedDate,
                    from = st.customFrom,
                    to = st.customTo,
                )
                _ui.update { it.copy(deviceDetail = d, selectedDevice = d.device, isLoadingDeviceDetail = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoadingDeviceDetail = false) }
                showToast(e.message ?: "Failed to load device")
            }
        }
    }

    fun setShowAddRule(show: Boolean) {
        _ui.update { it.copy(showAddRuleSheet = show) }
        if (show) {
            if (_ui.value.summary == null) loadSummary()
            if (_ui.value.rules == null) loadRules()
        }
    }

    fun setShowInstaller(show: Boolean) = _ui.update { it.copy(showInstallerSheet = show) }

    fun openAlerts() {
        _ui.update { it.copy(showAlertsSheet = true) }
        viewModelScope.launch {
            try {
                val resp = NetGlassApi.getAlerts(_ui.value.routerHost)
                _ui.update { it.copy(alerts = resp.alerts, unreadAlerts = 0) }
                if (resp.unread > 0) NetGlassApi.markAlertsRead(_ui.value.routerHost)
            } catch (_: Exception) {}
        }
    }

    fun closeAlerts() = _ui.update { it.copy(showAlertsSheet = false) }

    fun clearAlerts() {
        viewModelScope.launch {
            runCatching { NetGlassApi.clearAlerts(_ui.value.routerHost) }
            _ui.update { it.copy(alerts = emptyList(), unreadAlerts = 0) }
            showToast(tr("تم مسح التنبيهات", "Alerts cleared"))
        }
    }

    fun consumeToast() = _ui.update { it.copy(toast = null) }
    private fun showToast(msg: String) = _ui.update { it.copy(toast = msg) }

    fun pullToRefresh() {
        viewModelScope.launch {
            _ui.update { it.copy(isRefreshing = true) }
            try {
                val st = _ui.value
                val s = NetGlassApi.getSummary(
                    host = st.routerHost,
                    period = st.period,
                    net = st.netFilter,
                    date = st.selectedDate,
                    from = st.customFrom,
                    to = st.customTo,
                    showRouter = !st.hideRouterMacs,
                )
                val l = NetGlassApi.getLive(st.routerHost)
                val r = NetGlassApi.getRules(st.routerHost)
                _liveSpeed.value = LiveSpeedState(l.wanRxBps, l.wanTxBps, l.onlineClients.size, true)
                _ui.update { it.copy(summary = s, live = l, rules = r, unreadAlerts = s.unreadAlerts, usingRemote = NetGlassApi.usingRemote, error = null, isRefreshing = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.message ?: "Connection failed", isRefreshing = false) }
            }
        }
    }

    fun refreshAll() {
        loadSummary()
        loadLive(includeFullList = true)
        loadRules()
        loadWanPing()
    }

    fun setWanPingTarget(target: String) {
        if (_ui.value.wanPingTarget == target) return
        _ui.update { it.copy(wanPingTarget = target) }
        loadWanPing(force = true)
    }

    fun loadWanPing(force: Boolean = false) {
        if (isInstallerRunning) return
        viewModelScope.launch {
            _ui.update { it.copy(wanPingLoading = true) }
            try {
                val st = _ui.value
                val resp = NetGlassApi.getWanPing(st.routerHost, st.wanPingTarget, force)
                _ui.update { it.copy(wanPings = resp.wans, wanPingLoading = false) }
            } catch (_: Exception) {
                _ui.update { it.copy(wanPingLoading = false) }
            }
        }
    }

    fun loadSummary() {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = it.summary == null) }
            try {
                val st = _ui.value
                val s = NetGlassApi.getSummary(
                    host = st.routerHost,
                    period = st.period,
                    net = st.netFilter,
                    date = st.selectedDate,
                    from = st.customFrom,
                    to = st.customTo,
                    showRouter = !st.hideRouterMacs,
                )
                _ui.update { it.copy(summary = s, unreadAlerts = s.unreadAlerts, usingRemote = NetGlassApi.usingRemote, isLoading = false, error = null) }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoading = false, error = e.message ?: "Connection failed") }
            }
        }
    }

    fun loadLive(includeFullList: Boolean = false) {
        viewModelScope.launch {
            try {
                val l = NetGlassApi.getLive(_ui.value.routerHost)
                _liveSpeed.value = LiveSpeedState(l.wanRxBps, l.wanTxBps, l.onlineClients.size, true)
                if (includeFullList || _ui.value.tab == MainTab.LIVE) {
                    _ui.update { it.copy(live = l, usingRemote = NetGlassApi.usingRemote, error = null) }
                } else if (_ui.value.usingRemote != NetGlassApi.usingRemote) {
                    _ui.update { it.copy(usingRemote = NetGlassApi.usingRemote) }
                }
            } catch (_: Exception) {
                _liveSpeed.update { it.copy(connected = false) }
            }
        }
    }

    fun loadRules() {
        viewModelScope.launch {
            try {
                val r = NetGlassApi.getRules(_ui.value.routerHost)
                _ui.update { it.copy(rules = r) }
            } catch (_: Exception) {}
        }
    }

    fun saveRule(params: Map<String, String>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val ok = NetGlassApi.saveRule(_ui.value.routerHost, params)
                if (ok) {
                    showToast(tr("تم حفظ وتطبيق القاعدة ✓", "Rule applied ✓"))
                    loadRules()
                    loadSummary()
                    _ui.value.selectedDevice?.mac?.let { loadDeviceDetail(it) }
                    onDone()
                } else {
                    showToast(tr("فشل حفظ القاعدة", "Failed to save rule"))
                }
            } catch (e: Exception) {
                showToast(e.message ?: "Error")
            }
        }
    }

    fun toggleRule(id: String) {
        viewModelScope.launch {
            runCatching { NetGlassApi.toggleRule(_ui.value.routerHost, id) }
            loadRules()
            loadSummary()
            _ui.value.selectedDevice?.mac?.let { loadDeviceDetail(it) }
            showToast(tr("تم تحديث حالة القاعدة", "Rule updated"))
        }
    }

    fun setRandomMacGuard(enabled: Boolean, network: String) {
        viewModelScope.launch {
            try {
                val (ok, kickedNow) = NetGlassApi.setRandomMacGuard(_ui.value.routerHost, enabled, network)
                if (ok) {
                    val msg = if (enabled) {
                        if (kickedNow > 0) tr("تم التفعيل وطرد $kickedNow جهاز MAC عشوائي ✓", "Enabled & kicked $kickedNow random MAC device(s) ✓")
                        else tr("تم تفعيل طرد MAC العشوائي الدائم ✓", "Permanent randomized MAC Wi-Fi kick enabled ✓")
                    } else {
                        tr("تم إيقاف منع MAC العشوائي", "Randomized MAC guard disabled")
                    }
                    showToast(msg)
                    loadRules()
                    loadSummary()
                } else {
                    showToast(tr("فشل تحديث حماية MAC العشوائي", "Failed to update randomized MAC guard"))
                }
            } catch (e: Exception) {
                showToast(e.message ?: "Error")
            }
        }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch {
            runCatching { NetGlassApi.deleteRule(_ui.value.routerHost, id) }
            loadRules()
            loadSummary()
            _ui.value.selectedDevice?.mac?.let { loadDeviceDetail(it) }
            showToast(tr("تم حذف القاعدة", "Rule deleted"))
        }
    }

    fun kickDevice(mac: String) {
        viewModelScope.launch {
            val ok = runCatching { NetGlassApi.kickDevice(_ui.value.routerHost, mac) }.getOrDefault(false)
            showToast(
                if (ok) tr("تم فصل الجهاز من الواي فاي (10 ث)", "Device kicked from Wi-Fi (10s)")
                else tr("الجهاز غير متصل بالواي فاي حالياً", "Device is not online on Wi-Fi")
            )
            loadLive(includeFullList = true)
            loadSummary()
        }
    }

    fun renameDevice(mac: String, name: String, icon: String = "device") {
        viewModelScope.launch {
            val ok = runCatching { NetGlassApi.renameDevice(_ui.value.routerHost, mac, name, icon) }.getOrDefault(false)
            if (ok) {
                showToast(tr("تم حفظ الاسم والأيقونة ✓", "Name & icon saved ✓"))
                loadSummary()
                loadDeviceDetail(mac)
            }
        }
    }

    fun mergeDevice(srcMac: String, targetMac: String) {
        viewModelScope.launch {
            val ok = runCatching { NetGlassApi.mergeDevice(_ui.value.routerHost, srcMac, targetMac) }.getOrDefault(false)
            if (ok) {
                showToast(tr("تم دمج الأجهزة بنجاح ✓", "Devices merged ✓"))
                loadSummary()
                loadDeviceDetail(targetMac)
            } else {
                showToast(tr("تعذّر دمج الأجهزة", "Merge failed"))
            }
        }
    }

    fun unmergeDevice(macToUnmerge: String, keepViewingMac: String) {
        viewModelScope.launch {
            val ok = runCatching { NetGlassApi.unmergeDevice(_ui.value.routerHost, macToUnmerge) }.getOrDefault(false)
            if (ok) {
                showToast(tr("تم فصل العنوان بنجاح ✓", "MAC unmerged ✓"))
                loadSummary()
                if (macToUnmerge == keepViewingMac) openDevice(null)
                else loadDeviceDetail(keepViewingMac)
            }
        }
    }

    fun flushStorage() {
        viewModelScope.launch {
            val ok = runCatching { NetGlassApi.flushStorage(_ui.value.routerHost) }.getOrDefault(false)
            if (ok) {
                showToast(tr("تم حفظ السجل على الراوتر ✓", "History flushed ✓"))
                loadSummary()
            }
        }
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            try {
                val st = _ui.value
                val (fname, csv) = NetGlassApi.downloadCsv(
                    host = st.routerHost,
                    period = st.period,
                    net = st.netFilter,
                    date = st.selectedDate,
                    from = st.customFrom,
                    to = st.customTo,
                )
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                File(dir, fname).writeText(csv, Charsets.UTF_8)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, fname)
                    putExtra(Intent.EXTRA_TEXT, csv.take(64_000))
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(share, fname).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                showToast(tr("تم تجهيز التقرير: $fname", "Report ready: $fname"))
            } catch (e: Exception) {
                showToast(e.message ?: tr("فشل تصدير CSV", "CSV export failed"))
            }
        }
    }

    fun buildBackupJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exported_at", System.currentTimeMillis() / 1000L)
        root.put("router_host", _ui.value.routerHost)

        val aliasesArr = JSONArray()
        _ui.value.summary?.devices.orEmpty().forEach { d ->
            if (d.alias.isNotEmpty() || d.icon.isNotEmpty()) {
                aliasesArr.put(
                    JSONObject()
                        .put("mac", d.mac)
                        .put("name", d.alias.ifEmpty { d.name })
                        .put("icon", d.icon.ifEmpty { "device" })
                )
            }
        }
        root.put("aliases", aliasesArr)

        val rulesArr = JSONArray()
        _ui.value.rules?.blocks.orEmpty().forEach { r ->
            rulesArr.put(
                JSONObject()
                    .put("macs", JSONArray(r.macs))
                    .put("label", r.label)
                    .put("network", r.network)
                    .put("type", r.type)
                    .put("enabled", r.enabled)
                    .put("apps", JSONArray(r.apps))
                    .put("domains", JSONArray(r.domains))
                    .put("dl_kbps", r.dlKbps)
                    .put("ul_kbps", r.ulKbps)
                    .put("quota_period", r.quotaPeriod)
                    .put("limit_mb", r.limitMb)
                    .put("on_exceed", r.onExceed)
                    .put("throttle_kbps", r.throttleKbps)
                    .put("start_time", r.startTime)
                    .put("end_time", r.endTime)
            )
        }
        root.put("rules", rulesArr)
        return root.toString(2)
    }

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            try {
                val root = JSONObject(json)
                val host = _ui.value.routerHost
                var restoredAliases = 0
                var restoredRules = 0

                root.optJSONArray("aliases")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val mac = o.optString("mac")
                        val name = o.optString("name")
                        val icon = o.optString("icon", "device")
                        if (mac.isNotEmpty() && name.isNotEmpty()) {
                            if (runCatching { NetGlassApi.renameDevice(host, mac, name, icon) }.getOrDefault(false)) {
                                restoredAliases++
                            }
                        }
                    }
                }

                root.optJSONArray("rules")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val macsArr = o.optJSONArray("macs") ?: continue
                        val macs = (0 until macsArr.length()).mapNotNull { macsArr.optString(it).takeIf(String::isNotEmpty) }
                        if (macs.isEmpty()) continue
                        val p = mutableMapOf(
                            "new_rule" to "1",
                            "macs" to macs.joinToString(","),
                            "label" to o.optString("label"),
                            "network" to o.optString("network", "all"),
                            "type" to o.optString("type", "internet"),
                            "enabled" to if (o.optBoolean("enabled", true)) "1" else "0",
                            "dl_kbps" to o.optInt("dl_kbps", 0).toString(),
                            "ul_kbps" to o.optInt("ul_kbps", 0).toString(),
                            "quota_period" to o.optString("quota_period", "day"),
                            "limit_mb" to o.optInt("limit_mb", 0).toString(),
                            "on_exceed" to o.optString("on_exceed", "block"),
                            "throttle_kbps" to o.optInt("throttle_kbps", 512).toString(),
                            "start_time" to o.optString("start_time", "23:00"),
                            "end_time" to o.optString("end_time", "06:00"),
                        )
                        o.optJSONArray("apps")?.let { a ->
                            p["apps"] = (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotEmpty) }.joinToString(",")
                        }
                        o.optJSONArray("domains")?.let { d ->
                            p["domains"] = (0 until d.length()).mapNotNull { d.optString(it).takeIf(String::isNotEmpty) }.joinToString(",")
                        }
                        if (runCatching { NetGlassApi.saveRule(host, p) }.getOrDefault(false)) {
                            restoredRules++
                        }
                    }
                }

                refreshAll()
                showToast(tr("تمت الاستعادة: $restoredAliases أسماء، $restoredRules قواعد ✓", "Restored $restoredAliases aliases, $restoredRules rules ✓"))
            } catch (e: Exception) {
                showToast(tr("ملف النسخة الاحتياطية غير صالح", "Invalid backup file"))
            }
        }
    }

    private fun restartPolling() {
        pollJob?.cancel()
        tickCount = 0
        val sec = _ui.value.refreshSec
        if (sec <= 0) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(sec * 1000L)
                if (isInstallerRunning) continue
                tickCount++
                loadLive(includeFullList = _ui.value.tab == MainTab.LIVE)
                val summaryEvery = maxOf(1, 9 / sec)
                if (!isUserScrolling && tickCount % summaryEvery == 0 &&
                    (_ui.value.tab == MainTab.USAGE || _ui.value.tab == MainTab.NETWORKS)
                ) {
                    loadSummary()
                }
                val pingEvery = maxOf(1, 12 / sec)
                if (!isUserScrolling && tickCount % pingEvery == 0 &&
                    (_ui.value.tab == MainTab.NETWORKS || _ui.value.tab == MainTab.LIVE)
                ) {
                    loadWanPing()
                }
            }
        }
    }
}
