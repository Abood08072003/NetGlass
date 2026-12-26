package com.netglass.android.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netglass.android.data.AlertItem
import com.netglass.android.data.DeviceDetailResponse
import com.netglass.android.data.DeviceItem
import com.netglass.android.data.LiveResponse
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.NetGlassPrefs
import com.netglass.android.data.RulesResponse
import com.netglass.android.data.SummaryResponse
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
    val summary: SummaryResponse? = null,
    val live: LiveResponse? = null,
    val rules: RulesResponse? = null,
    val alerts: List<AlertItem> = emptyList(),
    val unreadAlerts: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val toast: String? = null,
    val themeId: AppThemeId = AppThemeId.AUTO_SYSTEM,
    val lang: String = "ar",
    val routerHost: String = "192.168.1.1",
    val refreshSec: Int = 3,
    val alertsEnabled: Boolean = true,
    val selectedDevice: DeviceItem? = null,
    val deviceDetail: DeviceDetailResponse? = null,
    val isLoadingDeviceDetail: Boolean = false,
    val showAddRuleSheet: Boolean = false,
    val showAlertsSheet: Boolean = false,
    val showInstallerSheet: Boolean = false,
    val showDatePicker: Boolean = false,
    val showCustomRangePicker: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = NetGlassPrefs(application)
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val _ui = MutableStateFlow(
        MainUiState(
            themeId = AppThemeId.fromId(prefs.themeId),
            lang = prefs.lang,
            routerHost = prefs.routerHost,
            refreshSec = prefs.refreshSec,
            alertsEnabled = prefs.alertsEnabled,
            hideRouterMacs = prefs.hideRouterMacs,
        )
    )
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private var pollJob: Job? = null

    init {
        AlertPollWorker.schedule(application, prefs.alertsEnabled)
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

    fun setEffectiveLight(isLight: Boolean) {
        if (prefs.lastEffectiveLight != isLight) {
            prefs.lastEffectiveLight = isLight
            NetGlassWidgetProvider.triggerRefresh(getApplication())
        }
    }

    fun setTab(tab: MainTab) {
        _ui.update { it.copy(tab = tab) }
        when (tab) {
            MainTab.RULES -> loadRules()
            MainTab.LIVE -> loadLive()
            else -> loadSummary()
        }
    }

    fun setPeriod(period: String) {
        if (period == "custom") {
            val t = effectiveToday()
            val curFrom = _ui.value.customFrom.ifEmpty { t.minusDays(6).format(dateFmt) }
            val curTo = _ui.value.customTo.ifEmpty { t.format(dateFmt) }
            _ui.update {
                it.copy(
                    period = "custom",
                    customFrom = curFrom,
                    customTo = curTo,
                    showCustomRangePicker = true,
                )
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
            val ok = NetGlassApi.testConnection(clean)
            showToast(
                if (ok) tr("تم الاتصال بالراوتر بنجاح ✓", "Connected to router ✓")
                else tr("تعذّر الاتصال بالعنوان $clean", "Could not reach $clean")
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
                    )
                    showToast(tr("تم إرسال إشعار تجريبي", "Notification sent"))
                } else {
                    showToast(tr("لا توجد تنبيهات جديدة", "No new alerts"))
                }
            } catch (e: Exception) {
                showToast(e.message ?: "Error")
            }
        }
    }

    fun openDevice(device: DeviceItem?) {
        _ui.update { it.copy(selectedDevice = device, deviceDetail = null, isLoadingDeviceDetail = device != null) }
        if (device != null) {
            loadDeviceDetail(device.mac)
        }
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

    fun refreshAll() {
        loadSummary()
        loadLive()
        loadRules()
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
                _ui.update { it.copy(summary = s, unreadAlerts = s.unreadAlerts, isLoading = false, error = null) }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoading = false, error = e.message ?: "Connection failed") }
            }
        }
    }

    fun loadLive() {
        viewModelScope.launch {
            try {
                val l = NetGlassApi.getLive(_ui.value.routerHost)
                _ui.update { it.copy(live = l, error = null) }
            } catch (_: Exception) {}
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
            loadLive()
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
                val outFile = File(context.cacheDir, fname)
                outFile.writeText(csv, Charsets.UTF_8)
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

    private fun restartPolling() {
        pollJob?.cancel()
        val sec = _ui.value.refreshSec
        if (sec <= 0) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(sec * 1000L)
                loadLive()
                if (_ui.value.tab == MainTab.USAGE || _ui.value.tab == MainTab.NETWORKS) {
                    loadSummary()
                }
            }
        }
    }
}
