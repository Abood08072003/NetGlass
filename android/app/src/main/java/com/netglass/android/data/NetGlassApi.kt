package com.netglass.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

object NetGlassApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun baseUrl(host: String): String {
        val clean = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .trimEnd('/')
            .ifEmpty { "192.168.1.1" }
        return "http://$clean/cgi-bin/netglass"
    }

    private suspend fun getJson(host: String, params: Map<String, String>): JSONObject =
        withContext(Dispatchers.IO) {
            val parsed = baseUrl(host).toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid router host: $host")
            val ub = parsed.newBuilder()
            params.forEach { (k, v) -> ub.addQueryParameter(k, v) }
            val req = Request.Builder().url(ub.build()).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw RuntimeException("HTTP ${resp.code}: ${body.take(120)}")
                }
                JSONObject(body)
            }
        }

    suspend fun getSummary(
        host: String,
        period: String = "day",
        net: String = "all",
        date: String = "",
    ): SummaryResponse {
        val p = mutableMapOf("action" to "summary", "period" to period, "net" to net)
        if (date.isNotEmpty()) p["date"] = date
        val j = getJson(host, p)

        val tObj = j.optJSONObject("totals")
        val byNetMap = mutableMapOf<String, Long>()
        tObj?.optJSONObject("by_net")?.let { bn ->
            bn.keys().forEach { k -> byNetMap[k] = bn.optLong(k, 0L) }
        }
        val totals = Totals(
            rx = tObj?.optLong("rx", 0L) ?: 0L,
            tx = tObj?.optLong("tx", 0L) ?: 0L,
            total = tObj?.optLong("total", 0L) ?: 0L,
            nlbwMonthTotal = tObj?.optLong("nlbw_month_total", 0L) ?: 0L,
            byNet = byNetMap,
        )

        val timeline = mutableListOf<TimelinePoint>()
        j.optJSONArray("timeline")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                timeline.add(
                    TimelinePoint(
                        key = o.optString("key"),
                        label = o.optString("label"),
                        rx = o.optLong("rx", 0L),
                        tx = o.optLong("tx", 0L),
                    )
                )
            }
        }

        val devices = mutableListOf<DeviceItem>()
        j.optJSONArray("devices")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val macs = jsonArrayToStrings(o.optJSONArray("macs"))
                val ips = jsonArrayToStrings(o.optJSONArray("ips"))
                val nets = mutableMapOf<String, Long>()
                o.optJSONObject("networks")?.let { nObj ->
                    nObj.keys().forEach { k -> nets[k] = nObj.optLong(k, 0L) }
                }
                val mac = o.optString("mac")
                val alias = o.optString("alias")
                val hostname = o.optString("hostname")
                val name = o.optString("name").ifEmpty { alias.ifEmpty { hostname.ifEmpty { mac.uppercase() } } }
                val blocksArr = o.optJSONArray("blocks")
                devices.add(
                    DeviceItem(
                        mac = mac,
                        macs = if (macs.isEmpty()) listOf(mac) else macs,
                        name = name,
                        alias = alias,
                        hostname = hostname,
                        icon = o.optString("icon", "device"),
                        rx = o.optLong("rx", 0L),
                        tx = o.optLong("tx", 0L),
                        total = o.optLong("total", 0L),
                        online = o.optBoolean("online", false),
                        currentSsid = o.optString("current_ssid"),
                        currentBand = o.optString("current_band"),
                        currentNet = o.optString("current_net"),
                        signal = o.optInt("signal", 0),
                        rxMbps = o.optDouble("rx_mbps", 0.0),
                        txMbps = o.optDouble("tx_mbps", 0.0),
                        liveRxBps = o.optLong("live_rx_bps", 0L),
                        liveTxBps = o.optLong("live_tx_bps", 0L),
                        ips = ips,
                        networks = nets,
                        isRandomMac = o.optBoolean("is_random_mac", false),
                        blocksCount = blocksArr?.length() ?: 0,
                    )
                )
            }
        }

        val netsObj = j.optJSONObject("networks")
        val ssids = mutableListOf<SsidInfo>()
        netsObj?.optJSONArray("ssids")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                ssids.add(
                    SsidInfo(
                        ssid = o.optString("ssid"),
                        band = o.optString("band"),
                        ifname = o.optString("ifname"),
                        network = o.optString("network"),
                        channel = o.optInt("channel", 0),
                        onlineCount = o.optInt("online_count", 0),
                        rx = o.optLong("rx", 0L),
                        tx = o.optLong("tx", 0L),
                        total = o.optLong("total", 0L),
                        liveDlBps = o.optLong("live_dl_bps", 0L),
                        liveUlBps = o.optLong("live_ul_bps", 0L),
                    )
                )
            }
        }

        val lans = mutableListOf<LanInfo>()
        netsObj?.optJSONArray("lans")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ssidNames = mutableListOf<String>()
                o.optJSONArray("ssids")?.let { sa ->
                    for (k in 0 until sa.length()) {
                        val sObj = sa.optJSONObject(k)
                        if (sObj != null) ssidNames.add(sObj.optString("ssid"))
                        else sa.optString(k).takeIf { it.isNotEmpty() }?.let(ssidNames::add)
                    }
                }
                lans.add(
                    LanInfo(
                        name = o.optString("name"),
                        label = o.optString("label", o.optString("name")),
                        shortLabel = o.optString("short_label", o.optString("name")),
                        device = o.optString("device"),
                        cidr = o.optString("cidr"),
                        onlineCount = o.optInt("online_count", 0),
                        rx = o.optLong("rx", 0L),
                        tx = o.optLong("tx", 0L),
                        total = o.optLong("total", 0L),
                        ssids = ssidNames,
                    )
                )
            }
        }

        val wans = mutableListOf<WanInfo>()
        netsObj?.optJSONArray("wans")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                wans.add(
                    WanInfo(
                        name = o.optString("name"),
                        device = o.optString("device"),
                        proto = o.optString("proto"),
                        ip = o.optString("ip"),
                        up = o.optBoolean("up", false),
                        rxBps = o.optLong("rx_bps", 0L),
                        txBps = o.optLong("tx_bps", 0L),
                    )
                )
            }
        }

        val stObj = j.optJSONObject("storage")
        val fsObj = stObj?.optJSONObject("fs")
        val storage = stObj?.let {
            StorageInfo(
                type = it.optString("type", "flash"),
                mount = it.optString("mount", "/overlay"),
                dataDir = it.optString("data_dir", "/etc/netglass/data"),
                totalKb = fsObj?.optLong("total_kb", 0L) ?: 0L,
                usedKb = fsObj?.optLong("used_kb", 0L) ?: 0L,
                availKb = fsObj?.optLong("avail_kb", 0L) ?: 0L,
                usePct = fsObj?.optInt("use_pct", 0) ?: 0,
            )
        }

        val liveObj = j.optJSONObject("live")
        return SummaryResponse(
            period = j.optString("period", period),
            date = j.optString("date"),
            today = j.optString("today"),
            netFilter = j.optString("net_filter", net),
            totals = totals,
            timeline = timeline,
            devices = devices,
            ssids = ssids,
            lans = lans,
            wans = wans,
            storage = storage,
            liveDlBps = liveObj?.optLong("wan_rx_bps", 0L) ?: 0L,
            liveUlBps = liveObj?.optLong("wan_tx_bps", 0L) ?: 0L,
            onlineCount = liveObj?.optInt("online_count", 0) ?: 0,
            unreadAlerts = j.optInt("unread_alerts", 0),
        )
    }

    suspend fun getLive(host: String): LiveResponse {
        val j = getJson(host, mapOf("action" to "live"))
        val hist = mutableListOf<SpeedPoint>()
        j.optJSONArray("speed_history")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                hist.add(
                    SpeedPoint(
                        ts = o.optLong("ts", 0L),
                        rxBps = o.optLong("rx_bps", 0L),
                        txBps = o.optLong("tx_bps", 0L),
                    )
                )
            }
        }
        val clients = mutableListOf<LiveClient>()
        j.optJSONArray("online_clients")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val mac = o.optString("mac")
                clients.add(
                    LiveClient(
                        mac = mac,
                        name = o.optString("name").ifEmpty { o.optString("hostname").ifEmpty { mac.uppercase() } },
                        ip = o.optString("ip"),
                        ssid = o.optString("current_ssid"),
                        band = o.optString("current_band"),
                        net = o.optString("current_net"),
                        signal = o.optInt("signal", 0),
                        rxMbps = o.optDouble("rx_mbps", 0.0),
                        txMbps = o.optDouble("tx_mbps", 0.0),
                        liveRxBps = o.optLong("live_rx_bps", 0L),
                        liveTxBps = o.optLong("live_tx_bps", 0L),
                    )
                )
            }
        }
        return LiveResponse(
            ts = j.optLong("ts", 0L),
            wanRxBps = j.optLong("wan_rx_bps", 0L),
            wanTxBps = j.optLong("wan_tx_bps", 0L),
            speedHistory = hist,
            onlineClients = clients,
        )
    }

    suspend fun getRules(host: String): RulesResponse {
        val j = getJson(host, mapOf("action" to "rules"))
        val blocks = mutableListOf<ControlRule>()
        j.optJSONArray("blocks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                blocks.add(
                    ControlRule(
                        id = o.optString("id"),
                        label = o.optString("label"),
                        macs = jsonArrayToStrings(o.optJSONArray("macs")),
                        network = o.optString("network", "all"),
                        type = o.optString("type", "internet"),
                        enabled = o.optBoolean("enabled", true),
                        apps = jsonArrayToStrings(o.optJSONArray("apps")),
                        domains = jsonArrayToStrings(o.optJSONArray("domains")),
                        dlKbps = o.optInt("dl_kbps", 0),
                        ulKbps = o.optInt("ul_kbps", 0),
                        quotaPeriod = o.optString("quota_period", "day"),
                        limitMb = o.optInt("limit_mb", 0),
                        onExceed = o.optString("on_exceed", "block"),
                        throttleKbps = o.optInt("throttle_kbps", 512),
                        startTime = o.optString("start_time", "23:00"),
                        endTime = o.optString("end_time", "06:00"),
                    )
                )
            }
        }
        val dynMap = mutableMapOf<String, DynamicRuleState>()
        j.optJSONObject("dynamic_state")?.let { ds ->
            ds.keys().forEach { k ->
                val o = ds.optJSONObject(k)
                if (o != null) {
                    dynMap[k] = DynamicRuleState(
                        type = o.optString("type"),
                        usedBytes = o.optLong("used_bytes", 0L),
                        limitBytes = o.optLong("limit_bytes", 0L),
                        pct = o.optDouble("pct", 0.0),
                        exceeded = o.optBoolean("exceeded", false),
                        enforced = o.optBoolean("enforced", false),
                    )
                }
            }
        }
        val availNets = mutableListOf<AvailNet>()
        j.optJSONArray("avail_nets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                availNets.add(
                    AvailNet(
                        name = o.optString("name"),
                        label = o.optString("label", o.optString("name")),
                        shortLabel = o.optString("short_label", o.optString("name")),
                    )
                )
            }
        }
        val catalog = mutableListOf<AppCatalogItem>()
        j.optJSONArray("app_catalog")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                catalog.add(
                    AppCatalogItem(
                        id = o.optString("id"),
                        ar = o.optString("ar"),
                        en = o.optString("en"),
                    )
                )
            }
        }
        return RulesResponse(
            blocks = blocks,
            dynamicState = dynMap,
            availNets = availNets,
            hasString = j.optBoolean("has_string", false),
            appCatalog = catalog,
        )
    }

    suspend fun saveRule(host: String, params: Map<String, String>): Boolean {
        val full = mutableMapOf("action" to "save_rule")
        full.putAll(params)
        return getJson(host, full).optBoolean("ok", false)
    }

    suspend fun toggleRule(host: String, id: String): Boolean =
        getJson(host, mapOf("action" to "toggle_rule", "id" to id)).optBoolean("ok", false)

    suspend fun deleteRule(host: String, id: String): Boolean =
        getJson(host, mapOf("action" to "delete_rule", "id" to id)).optBoolean("ok", false)

    suspend fun kickDevice(host: String, mac: String): Boolean =
        getJson(host, mapOf("action" to "kick", "mac" to mac)).optBoolean("ok", false)

    suspend fun renameDevice(host: String, mac: String, name: String, icon: String = "phone"): Boolean =
        getJson(host, mapOf("action" to "rename", "mac" to mac, "name" to name, "icon" to icon)).optBoolean("ok", false)

    suspend fun flushStorage(host: String): Boolean =
        getJson(host, mapOf("action" to "flush")).optBoolean("ok", false)

    suspend fun getAlerts(host: String): AlertsResponse {
        val j = getJson(host, mapOf("action" to "alerts"))
        val items = mutableListOf<AlertItem>()
        j.optJSONArray("alerts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                items.add(
                    AlertItem(
                        id = o.optString("id"),
                        type = o.optString("type"),
                        name = o.optString("name"),
                        mac = o.optString("mac"),
                        network = o.optString("network"),
                        ssid = o.optString("ssid"),
                        band = o.optString("band"),
                        window = o.optString("window"),
                        actionTaken = o.optString("action_taken"),
                        limitMb = o.optInt("limit_mb", 0),
                        usePct = o.optInt("use_pct", 0),
                        ts = o.optLong("ts", 0L),
                        read = o.optBoolean("read", false),
                    )
                )
            }
        }
        return AlertsResponse(alerts = items, unread = j.optInt("unread", 0))
    }

    suspend fun markAlertsRead(host: String) {
        runCatching { getJson(host, mapOf("action" to "alerts_read")) }
    }

    suspend fun clearAlerts(host: String): Boolean =
        getJson(host, mapOf("action" to "alerts_clear")).optBoolean("ok", false)

    suspend fun testConnection(host: String): Boolean =
        runCatching { getLive(host).ts >= 0 }.getOrDefault(false)

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            arr.optString(i).takeIf { it.isNotEmpty() }?.let(out::add)
        }
        return out
    }

    fun fmtBytes(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = bytes.coerceAtLeast(0).toDouble()
        var idx = 0
        while (v >= 1024.0 && idx < units.lastIndex) {
            v /= 1024.0
            idx++
        }
        return if (idx == 0) "${v.toLong()} B"
        else String.format(Locale.US, "%.2f %s", v, units[idx])
    }

    fun fmtBytesParts(bytes: Long): Pair<String, String> {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = bytes.coerceAtLeast(0).toDouble()
        var idx = 0
        while (v >= 1024.0 && idx < units.lastIndex) {
            v /= 1024.0
            idx++
        }
        val num = if (idx == 0) "${v.toLong()}" else String.format(Locale.US, "%.2f", v)
        return num to units[idx]
    }

    fun fmtSpeed(bps: Long): String {
        val bytesPerSec = bps.coerceAtLeast(0) / 8.0
        val units = arrayOf("B/s", "KB/s", "MB/s", "GB/s")
        var v = bytesPerSec
        var idx = 0
        while (v >= 1024.0 && idx < units.lastIndex) {
            v /= 1024.0
            idx++
        }
        return if (idx == 0) "${v.toLong()} B/s"
        else String.format(Locale.US, "%.1f %s", v, units[idx])
    }
}
