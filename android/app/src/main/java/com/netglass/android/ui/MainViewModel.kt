package com.netglass.android.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netglass.android.data.AlertItem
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

enum class MainTab { USAGE, RULES, NETWORKS, LIVE, SETTINGS }

data class MainUiState(
    val tab: MainTab = MainTab.USAGE,
    val period: String = "day",
    val netFilter: String = "all",
    val searchQuery: String = "",
    val summary: SummaryResponse? = null,
    val live: LiveResponse? = null,
    val rules: RulesResponse? = null,
    val alerts: List<AlertItem> = emptyList(),
    val unreadAlerts: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val toast: String? = null,
    val themeId: AppThemeId = AppThemeId.AURORA,
    val lang: String = "ar",
    val routerHost: String = "192.168.1.1",
    val refreshSec: Int = 3,
    val alertsEnabled: Boolean = true,
    val selectedDevice: DeviceItem? = null,
    val showAddRuleSheet: Boolean = false,
    val showAlertsSheet: Boolean = false,
    val showInstallerSheet: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = NetGlassPrefs(application)
    private val _ui = MutableStateFlow(
        MainUiState(
            themeId = AppThemeId.fromId(prefs.themeId),
            lang = prefs.lang,
            routerHost = prefs.routerHost,
            refreshSec = prefs.refreshSec,
            alertsEnabled = prefs.alertsEnabled,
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

    fun setTab(tab: MainTab) {
        _ui.update { it.copy(tab = tab) }
        when (tab) {
            MainTab.RULES -> loadRules()
            MainTab.LIVE -> loadLive()
            else -> loadSummary()
        }
    }

    fun setPeriod(period: String) {
        _ui.update { it.copy(period = period) }
        loadSummary()
    }

    fun setNetFilter(net: String) {
        _ui.update { it.copy(netFilter = net) }
        loadSummary()
    }

    fun setSearchQuery(q: String) {
        _ui.update { it.copy(searchQuery = q) }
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

    fun openDevice(device: DeviceItem?) = _ui.update { it.copy(selectedDevice = device) }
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
                val s = NetGlassApi.getSummary(_ui.value.routerHost, _ui.value.period, _ui.value.netFilter)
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
            showToast(tr("تم تحديث حالة القاعدة", "Rule updated"))
        }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch {
            runCatching { NetGlassApi.deleteRule(_ui.value.routerHost, id) }
            loadRules()
            loadSummary()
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

    fun renameDevice(mac: String, name: String) {
        viewModelScope.launch {
            val ok = runCatching { NetGlassApi.renameDevice(_ui.value.routerHost, mac, name) }.getOrDefault(false)
            if (ok) {
                showToast(tr("تم حفظ الاسم ✓", "Name saved ✓"))
                loadSummary()
                _ui.update { it.copy(selectedDevice = null) }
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
