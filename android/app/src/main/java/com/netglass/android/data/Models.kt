package com.netglass.android.data

import androidx.compose.runtime.Immutable

@Immutable
data class Totals(
    val rx: Long = 0,
    val tx: Long = 0,
    val total: Long = 0,
    val nlbwMonthTotal: Long = 0,
    val byNet: Map<String, Long> = emptyMap(),
)

@Immutable
data class TimelinePoint(
    val key: String,
    val label: String,
    val rx: Long,
    val tx: Long,
)

@Immutable
data class DeviceBlockBadge(
    val id: String,
    val network: String,
    val type: String,
    val appCount: Int,
    val dlKbps: Int,
    val ulKbps: Int,
    val limitMb: Int,
    val quotaPeriod: String,
    val usedBytes: Long,
    val limitBytes: Long,
    val pct: Double,
    val enforced: Boolean,
    val startTime: String,
    val endTime: String,
)

@Immutable
data class DeviceItem(
    val mac: String,
    val macs: List<String>,
    val name: String,
    val alias: String,
    val hostname: String,
    val icon: String,
    val rx: Long,
    val tx: Long,
    val total: Long,
    val online: Boolean,
    val currentSsid: String,
    val currentBand: String,
    val currentNet: String,
    val signal: Int,
    val rxMbps: Double,
    val txMbps: Double,
    val liveRxBps: Long,
    val liveTxBps: Long,
    val ips: List<String>,
    val networks: Map<String, Long>,
    val isRandomMac: Boolean,
    val mergedCount: Int,
    val blocksCount: Int,
    val blocks: List<DeviceBlockBadge> = emptyList(),
)

@Immutable
data class SsidUsageItem(
    val ssid: String,
    val net: String,
    val band: String,
    val rx: Long,
    val tx: Long,
    val total: Long,
)

@Immutable
data class NetworkUsageItem(
    val net: String,
    val label: String,
    val rx: Long,
    val tx: Long,
    val total: Long,
)

@Immutable
data class ProtocolUsageItem(
    val name: String,
    val rx: Long,
    val tx: Long,
    val total: Long,
)

@Immutable
data class MacDetailItem(
    val mac: String,
    val random: Boolean,
    val online: Boolean,
    val ssid: String,
    val hostname: String,
)

@Immutable
data class DeviceDetailResponse(
    val device: DeviceItem,
    val macsDetail: List<MacDetailItem>,
    val totals: Totals,
    val timeline: List<TimelinePoint>,
    val byNetwork: List<NetworkUsageItem>,
    val bySsid: List<SsidUsageItem>,
    val protocols: List<ProtocolUsageItem>,
    val rules: List<ControlRule>,
    val dynamicState: Map<String, DynamicRuleState>,
    val availNets: List<AvailNet>,
    val appCatalog: List<AppCatalogItem>,
    val hasString: Boolean,
)

@Immutable
data class SsidInfo(
    val ssid: String,
    val band: String,
    val ifname: String,
    val network: String,
    val channel: Int,
    val onlineCount: Int,
    val rx: Long,
    val tx: Long,
    val total: Long,
    val liveDlBps: Long,
    val liveUlBps: Long,
)

@Immutable
data class LanInfo(
    val name: String,
    val label: String,
    val shortLabel: String,
    val device: String,
    val cidr: String,
    val onlineCount: Int,
    val rx: Long,
    val tx: Long,
    val total: Long,
    val ssids: List<String>,
)

@Immutable
data class WanInfo(
    val name: String,
    val device: String,
    val proto: String,
    val ip: String,
    val up: Boolean,
    val rxBps: Long,
    val txBps: Long,
)

@Immutable
data class StorageInfo(
    val type: String,
    val mount: String,
    val dataDir: String,
    val totalKb: Long,
    val usedKb: Long,
    val availKb: Long,
    val usePct: Int,
)

@Immutable
data class SummaryResponse(
    val period: String,
    val date: String,
    val from: String,
    val to: String,
    val today: String,
    val netFilter: String,
    val totals: Totals,
    val timeline: List<TimelinePoint>,
    val devices: List<DeviceItem>,
    val ssids: List<SsidInfo>,
    val lans: List<LanInfo>,
    val wans: List<WanInfo>,
    val storage: StorageInfo?,
    val liveDlBps: Long,
    val liveUlBps: Long,
    val onlineCount: Int,
    val unreadAlerts: Int,
)

@Immutable
data class SpeedPoint(
    val ts: Long,
    val rxBps: Long,
    val txBps: Long,
)

@Immutable
data class LiveClient(
    val mac: String,
    val name: String,
    val ip: String,
    val ssid: String,
    val band: String,
    val net: String,
    val signal: Int,
    val rxMbps: Double,
    val txMbps: Double,
    val liveRxBps: Long,
    val liveTxBps: Long,
)

@Immutable
data class LiveResponse(
    val ts: Long,
    val wanRxBps: Long,
    val wanTxBps: Long,
    val speedHistory: List<SpeedPoint>,
    val onlineClients: List<LiveClient>,
)

@Immutable
data class ControlRule(
    val id: String,
    val label: String,
    val macs: List<String>,
    val network: String,
    val type: String,
    val enabled: Boolean,
    val apps: List<String>,
    val domains: List<String>,
    val dlKbps: Int,
    val ulKbps: Int,
    val quotaPeriod: String,
    val limitMb: Int,
    val onExceed: String,
    val throttleKbps: Int,
    val startTime: String,
    val endTime: String,
)

@Immutable
data class DynamicRuleState(
    val type: String,
    val usedBytes: Long,
    val limitBytes: Long,
    val pct: Double,
    val exceeded: Boolean,
    val enforced: Boolean,
)

@Immutable
data class AvailNet(
    val name: String,
    val label: String,
    val shortLabel: String,
)

@Immutable
data class AppCatalogItem(
    val id: String,
    val ar: String,
    val en: String,
)

@Immutable
data class OnlineRandomMac(
    val mac: String,
    val name: String,
    val ssid: String,
    val network: String,
)

@Immutable
data class RandomMacGuardStatus(
    val enabled: Boolean = false,
    val network: String = "all",
    val updatedAt: Long = 0L,
    val daemonRunning: Boolean = false,
    val onlineRandomCount: Int = 0,
    val onlineRandomMacs: List<OnlineRandomMac> = emptyList(),
    val kickedTotal: Int = 0,
)

@Immutable
data class RulesResponse(
    val blocks: List<ControlRule>,
    val dynamicState: Map<String, DynamicRuleState>,
    val availNets: List<AvailNet>,
    val hasString: Boolean,
    val appCatalog: List<AppCatalogItem>,
    val randomMacGuard: RandomMacGuardStatus = RandomMacGuardStatus(),
)

@Immutable
data class AlertItem(
    val id: String,
    val type: String,
    val name: String,
    val mac: String,
    val network: String,
    val ssid: String,
    val band: String,
    val window: String,
    val actionTaken: String,
    val limitMb: Int,
    val usePct: Int,
    val ts: Long,
    val read: Boolean,
)

@Immutable
data class AlertsResponse(
    val alerts: List<AlertItem>,
    val unread: Int,
)

@Immutable
data class LiveSpeedState(
    val dlBps: Long = 0L,
    val ulBps: Long = 0L,
    val onlineCount: Int = 0,
    val connected: Boolean = true,
)

@Immutable
data class WanPingItem(
    val name: String,
    val device: String,
    val proto: String,
    val ip: String,
    val up: Boolean,
    val avgMs: Double,
    val minMs: Double,
    val maxMs: Double,
    val lossPct: Int,
    val status: String,
)

@Immutable
data class WanPingResponse(
    val ts: Long,
    val target: String,
    val wans: List<WanPingItem>,
)
