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
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val fastLanClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    @Volatile var remoteUrl: String = ""
        private set
    @Volatile var apiToken: String = ""
        private set
    @Volatile var cfClientId: String = ""
        private set
    @Volatile var cfClientSecret: String = ""
        private set
    @Volatile var autoFallback: Boolean = true
        private set
    @Volatile var usingRemote: Boolean = false
        private set

    fun configureAuth(
        remoteUrl: String,
        apiToken: String,
        cfClientId: String,
        cfClientSecret: String,
        autoFallback: Boolean,
    ) {
        this.remoteUrl = remoteUrl.trim().trimEnd('/')
        this.apiToken = apiToken.trim()
        this.cfClientId = cfClientId.trim()
        this.cfClientSecret = cfClientSecret.trim()
        this.autoFallback = autoFallback
        if (this.remoteUrl.isEmpty()) usingRemote = false
    }

    private fun baseUrl(hostOrUrl: String): String {
        val raw = hostOrUrl.trim().trimEnd('/').ifEmpty { "192.168.1.1" }
        val withScheme = if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            raw
        } else {
            "http://$raw"
        }
        return if (withScheme.endsWith("/cgi-bin/netglass")) withScheme else "$withScheme/cgi-bin/netglass"
    }

    private fun executeOnce(httpClient: OkHttpClient, target: String, params: Map<String, String>): Pair<String, String> {
        val parsed = baseUrl(target).toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid router endpoint: $target")
        val ub = parsed.newBuilder()
        params.forEach { (k, v) -> ub.addQueryParameter(k, v) }
        val rb = Request.Builder().url(ub.build()).get()
        if (apiToken.isNotEmpty()) {
            rb.header("X-NetGlass-Token", apiToken)
            rb.header("Authorization", "Bearer $apiToken")
        }
        if (cfClientId.isNotEmpty() && cfClientSecret.isNotEmpty()) {
            rb.header("CF-Access-Client-Id", cfClientId)
            rb.header("CF-Access-Client-Secret", cfClientSecret)
        }
        httpClient.newCall(rb.build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw RuntimeException("HTTP ${resp.code}: ${body.take(120)}")
            }
            val cd = resp.header("Content-Disposition").orEmpty()
            return body to cd
        }
    }

    private suspend fun getRaw(host: String, params: Map<String, String>): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val hasRemote = autoFallback && remoteUrl.isNotEmpty() &&
                !host.trim().equals(remoteUrl, ignoreCase = true)
            if (!hasRemote) {
                val res = executeOnce(client, host, params)
                usingRemote = host.trim().startsWith("https://", ignoreCase = true)
                return@withContext res
            }
            try {
                val res = executeOnce(fastLanClient, host, params)
                usingRemote = false
                res
            } catch (lanErr: Exception) {
                val res = executeOnce(client, remoteUrl, params)
                usingRemote = true
                res
            }
        }

    private suspend fun getJson(host: String, params: Map<String, String>): JSONObject {
        val (body, _) = getRaw(host, params)
        return JSONObject(body)
    }

    private fun parseLongOrNestedTotal(parent: JSONObject, key: String): Long {
        val nested = parent.optJSONObject(key)
        return if (nested != null) {
            nested.optLong("total", nested.optLong("rx", 0L) + nested.optLong("tx", 0L))
        } else {
            parent.optLong(key, 0L)
        }
    }

    private fun parseTimeline(arr: JSONArray?): List<TimelinePoint> {
        val out = mutableListOf<TimelinePoint>()
        if (arr == null) return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                TimelinePoint(
                    key = o.optString("key"),
                    label = o.optString("label"),
                    rx = o.optLong("rx", 0L),
                    tx = o.optLong("tx", 0L),
                )
            )
        }
        return out
    }

    private fun parseBlockBadges(arr: JSONArray?): List<DeviceBlockBadge> {
        val out = mutableListOf<DeviceBlockBadge>()
        if (arr == null) return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                DeviceBlockBadge(
                    id = o.optString("id"),
                    network = o.optString("network", "all"),
                    type = o.optString("type", "internet"),
                    appCount = o.optInt("app_count", 0),
                    dlKbps = o.optInt("dl_kbps", 0),
                    ulKbps = o.optInt("ul_kbps", 0),
                    limitMb = o.optInt("limit_mb", 0),
                    quotaPeriod = o.optString("quota_period", "day"),
                    usedBytes = o.optLong("used_bytes", 0L),
                    limitBytes = o.optLong("limit_bytes", 0L),
                    pct = o.optDouble("pct", 0.0),
                    enforced = o.optBoolean("enforced", false),
                    startTime = o.optString("start_time"),
                    endTime = o.optString("end_time"),
                )
            )
        }
        return out
    }

    private fun parseControlRules(arr: JSONArray?): List<ControlRule> {
        val out = mutableListOf<ControlRule>()
        if (arr == null) return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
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
        return out
    }

    private fun parseDynamicState(ds: JSONObject?): Map<String, DynamicRuleState> {
        val out = mutableMapOf<String, DynamicRuleState>()
        if (ds == null) return out
        ds.keys().forEach { k ->
            val o = ds.optJSONObject(k)
            if (o != null) {
                out[k] = DynamicRuleState(
                    type = o.optString("type"),
                    usedBytes = o.optLong("used_bytes", 0L),
                    limitBytes = o.optLong("limit_bytes", 0L),
                    pct = o.optDouble("pct", 0.0),
                    exceeded = o.optBoolean("exceeded", false),
                    enforced = o.optBoolean("enforced", false),
                )
            }
        }
        return out
    }

    private fun parseAvailNets(arr: JSONArray?): List<AvailNet> {
        val out = mutableListOf<AvailNet>()
        if (arr == null) return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                AvailNet(
                    name = o.optString("name"),
                    label = o.optString("label", o.optString("name")),
                    shortLabel = o.optString("short_label", o.optString("name")),
                )
            )
        }
        return out
    }

    private fun parseAppCatalog(arr: JSONArray?): List<AppCatalogItem> {
        val out = mutableListOf<AppCatalogItem>()
        if (arr == null) return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                AppCatalogItem(
                    id = o.optString("id"),
                    ar = o.optString("ar"),
                    en = o.optString("en"),
                )
            )
        }
        return out
    }

    private fun parseDevice(o: JSONObject): DeviceItem {
        val macs = jsonArrayToStrings(o.optJSONArray("macs"))
        val ips = jsonArrayToStrings(o.optJSONArray("ips"))
        val nets = mutableMapOf<String, Long>()
        o.optJSONObject("networks")?.let { nObj ->
            nObj.keys().forEach { k -> nets[k] = parseLongOrNestedTotal(nObj, k) }
        }
        val mac = o.optString("mac")
        val alias = o.optString("alias")
        val hostname = o.optString("hostname")
        val name = o.optString("name").ifEmpty { alias.ifEmpty { hostname.ifEmpty { mac.uppercase() } } }
        val blockBadges = parseBlockBadges(o.optJSONArray("blocks"))
        return DeviceItem(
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
            mergedCount = o.optInt("merged_count", if (macs.isEmpty()) 1 else macs.size),
            blocksCount = blockBadges.size,
            blocks = blockBadges,
        )
    }

    suspend fun getSummary(
        host: String,
        period: String = "day",
        net: String = "all",
        date: String = "",
        from: String = "",
        to: String = "",
        showRouter: Boolean = false,
    ): SummaryResponse {
        val p = mutableMapOf("action" to "summary", "period" to period, "net" to net)
        if (date.isNotEmpty()) p["date"] = date
        if (period == "custom") {
            if (from.isNotEmpty()) p["from"] = from
            if (to.isNotEmpty()) p["to"] = to
        }
        if (showRouter) p["show_router"] = "1"
        val j = getJson(host, p)

        val tObj = j.optJSONObject("totals")
        val byNetMap = mutableMapOf<String, Long>()
        tObj?.optJSONObject("by_net")?.let { bn ->
            bn.keys().forEach { k -> byNetMap[k] = parseLongOrNestedTotal(bn, k) }
        }
        val totals = Totals(
            rx = tObj?.optLong("rx", 0L) ?: 0L,
            tx = tObj?.optLong("tx", 0L) ?: 0L,
            total = tObj?.optLong("total", 0L) ?: 0L,
            nlbwMonthTotal = tObj?.optLong("nlbw_month_total", 0L) ?: 0L,
            byNet = byNetMap,
        )

        val timeline = parseTimeline(j.optJSONArray("timeline"))

        val devices = mutableListOf<DeviceItem>()
        j.optJSONArray("devices")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                devices.add(parseDevice(o))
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
        fun addWanObj(key: String, o: JSONObject) {
            val nm = o.optString("name").ifEmpty { key }
            wans.add(
                WanInfo(
                    name = nm,
                    device = o.optString("device"),
                    proto = o.optString("proto"),
                    ip = o.optString("ip"),
                    up = o.optBoolean("up", true),
                    rxBps = o.optLong("rx_bps", 0L),
                    txBps = o.optLong("tx_bps", 0L),
                )
            )
        }
        val wansArr = netsObj?.optJSONArray("wans")
        val wansObj = netsObj?.optJSONObject("wans")
        if (wansArr != null) {
            for (i in 0 until wansArr.length()) {
                val o = wansArr.optJSONObject(i) ?: continue
                addWanObj("wan$i", o)
            }
        } else if (wansObj != null) {
            val keys = mutableListOf<String>()
            wansObj.keys().forEach { keys.add(it) }
            keys.sort()
            keys.forEach { k ->
                val o = wansObj.optJSONObject(k)
                if (o != null) addWanObj(k, o)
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
            from = j.optString("from"),
            to = j.optString("to"),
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

    suspend fun getDevice(
        host: String,
        mac: String,
        period: String = "day",
        date: String = "",
        from: String = "",
        to: String = "",
    ): DeviceDetailResponse {
        val p = mutableMapOf("action" to "device", "mac" to mac, "period" to period)
        if (date.isNotEmpty()) p["date"] = date
        if (period == "custom") {
            if (from.isNotEmpty()) p["from"] = from
            if (to.isNotEmpty()) p["to"] = to
        }
        val j = getJson(host, p)
        val devObj = j.optJSONObject("device") ?: JSONObject().put("mac", mac)
        val tObj = j.optJSONObject("totals")
        val rx = tObj?.optLong("rx", 0L) ?: 0L
        val tx = tObj?.optLong("tx", 0L) ?: 0L
        val tot = tObj?.optLong("total", rx + tx) ?: (rx + tx)
        val dev = parseDevice(devObj).copy(rx = rx, tx = tx, total = tot)

        val macsDetail = mutableListOf<MacDetailItem>()
        j.optJSONArray("macs_detail")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                macsDetail.add(
                    MacDetailItem(
                        mac = o.optString("mac"),
                        random = o.optBoolean("random", false),
                        online = o.optBoolean("online", false),
                        ssid = o.optString("ssid"),
                        hostname = o.optString("hostname"),
                    )
                )
            }
        }

        val byNet = mutableListOf<NetworkUsageItem>()
        j.optJSONArray("by_network")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                byNet.add(
                    NetworkUsageItem(
                        net = o.optString("net"),
                        label = o.optString("label", o.optString("net")),
                        rx = o.optLong("rx", 0L),
                        tx = o.optLong("tx", 0L),
                        total = o.optLong("total", 0L),
                    )
                )
            }
        }

        val bySsid = mutableListOf<SsidUsageItem>()
        j.optJSONArray("by_ssid")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                bySsid.add(
                    SsidUsageItem(
                        ssid = o.optString("ssid"),
                        net = o.optString("net"),
                        band = o.optString("band"),
                        rx = o.optLong("rx", 0L),
                        tx = o.optLong("tx", 0L),
                        total = o.optLong("total", 0L),
                    )
                )
            }
        }

        val protocols = mutableListOf<ProtocolUsageItem>()
        j.optJSONArray("protocols")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                protocols.add(
                    ProtocolUsageItem(
                        name = o.optString("name"),
                        rx = o.optLong("rx", 0L),
                        tx = o.optLong("tx", 0L),
                        total = o.optLong("total", 0L),
                    )
                )
            }
        }

        return DeviceDetailResponse(
            device = dev,
            macsDetail = macsDetail,
            totals = Totals(rx = rx, tx = tx, total = tot),
            timeline = parseTimeline(j.optJSONArray("timeline")),
            byNetwork = byNet,
            bySsid = bySsid,
            protocols = protocols,
            rules = parseControlRules(j.optJSONArray("rules")),
            dynamicState = parseDynamicState(j.optJSONObject("dynamic_state")),
            availNets = parseAvailNets(j.optJSONArray("avail_nets")),
            appCatalog = parseAppCatalog(j.optJSONArray("app_catalog")),
            hasString = j.optBoolean("has_string", false),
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
        val gObj = j.optJSONObject("random_mac_guard")
        val onlineRand = mutableListOf<OnlineRandomMac>()
        gObj?.optJSONArray("online_random_macs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                onlineRand.add(
                    OnlineRandomMac(
                        mac = o.optString("mac"),
                        name = o.optString("name").ifEmpty { o.optString("mac").uppercase() },
                        ssid = o.optString("ssid"),
                        network = o.optString("network"),
                    )
                )
            }
        }
        val guard = if (gObj != null) {
            RandomMacGuardStatus(
                enabled = gObj.optBoolean("enabled", false),
                network = gObj.optString("network", "all").ifEmpty { "all" },
                updatedAt = gObj.optLong("updated_at", 0L),
                daemonRunning = gObj.optBoolean("daemon_running", false),
                onlineRandomCount = gObj.optInt("online_random_count", onlineRand.size),
                onlineRandomMacs = onlineRand,
                kickedTotal = gObj.optInt("kicked_total", 0),
            )
        } else RandomMacGuardStatus()
        return RulesResponse(
            blocks = parseControlRules(j.optJSONArray("blocks")),
            dynamicState = parseDynamicState(j.optJSONObject("dynamic_state")),
            availNets = parseAvailNets(j.optJSONArray("avail_nets")),
            hasString = j.optBoolean("has_string", false),
            appCatalog = parseAppCatalog(j.optJSONArray("app_catalog")),
            randomMacGuard = guard,
        )
    }

    suspend fun setRandomMacGuard(host: String, enabled: Boolean, network: String): Pair<Boolean, Int> {
        val j = getJson(
            host,
            mapOf(
                "action" to "set_random_mac_guard",
                "enabled" to if (enabled) "1" else "0",
                "network" to network.ifEmpty { "all" },
            ),
        )
        return j.optBoolean("ok", false) to j.optInt("kicked_now", 0)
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

    suspend fun renameDevice(host: String, mac: String, name: String, icon: String = "device"): Boolean =
        getJson(host, mapOf("action" to "rename", "mac" to mac, "name" to name, "icon" to icon)).optBoolean("ok", false)

    suspend fun mergeDevice(host: String, srcMac: String, targetMac: String): Boolean =
        getJson(host, mapOf("action" to "merge", "mac" to srcMac, "target_mac" to targetMac)).optBoolean("ok", false)

    suspend fun unmergeDevice(host: String, mac: String): Boolean =
        getJson(host, mapOf("action" to "unmerge", "mac" to mac)).optBoolean("ok", false)

    suspend fun flushStorage(host: String): Boolean =
        getJson(host, mapOf("action" to "flush")).optBoolean("ok", false)

    suspend fun downloadCsv(
        host: String,
        period: String,
        net: String,
        date: String,
        from: String = "",
        to: String = "",
    ): Pair<String, String> {
        val p = mutableMapOf("action" to "export_csv", "period" to period, "net" to net)
        if (date.isNotEmpty()) p["date"] = date
        if (period == "custom") {
            if (from.isNotEmpty()) p["from"] = from
            if (to.isNotEmpty()) p["to"] = to
        }
        val (body, cd) = getRaw(host, p)
        val fname = Regex("filename=\"?([^\";]+)\"?").find(cd)?.groupValues?.getOrNull(1)
            ?: "netglass-report.csv"
        return fname to body
    }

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

    suspend fun getWanPing(host: String, target: String = "1.1.1.1", force: Boolean = false): WanPingResponse {
        val p = mutableMapOf("action" to "ping", "target" to target)
        if (force) p["force"] = "1"
        val j = getJson(host, p)
        val list = mutableListOf<WanPingItem>()
        j.optJSONArray("wans")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    WanPingItem(
                        name = o.optString("name"),
                        device = o.optString("device"),
                        proto = o.optString("proto"),
                        ip = o.optString("ip"),
                        up = o.optBoolean("up", false),
                        avgMs = o.optDouble("avg_ms", -1.0),
                        minMs = o.optDouble("min_ms", -1.0),
                        maxMs = o.optDouble("max_ms", -1.0),
                        lossPct = o.optInt("loss_pct", 100),
                        status = o.optString("status", "timeout"),
                    )
                )
            }
        }
        return WanPingResponse(
            ts = j.optLong("ts", 0L),
            target = j.optString("target", target),
            wans = list,
        )
    }

    suspend fun testConnection(host: String): Boolean =
        runCatching { getLive(host).ts >= 0 }.getOrDefault(false)

    suspend fun testDirectEndpoint(
        target: String,
        token: String,
        cfId: String,
        cfSecret: String,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val clean = target.trim().trimEnd('/')
            if (clean.isEmpty()) return@withContext false to "Empty URL"
            val parsed = baseUrl(clean).toHttpUrlOrNull()
                ?: return@withContext false to "Invalid URL"
            val ub = parsed.newBuilder().addQueryParameter("action", "live")
            val rb = Request.Builder().url(ub.build()).get()
            if (token.trim().isNotEmpty()) {
                rb.header("X-NetGlass-Token", token.trim())
                rb.header("Authorization", "Bearer ${token.trim()}")
            }
            if (cfId.trim().isNotEmpty() && cfSecret.trim().isNotEmpty()) {
                rb.header("CF-Access-Client-Id", cfId.trim())
                rb.header("CF-Access-Client-Secret", cfSecret.trim())
            }
            client.newCall(rb.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext false to "HTTP ${resp.code}"
                }
                val j = JSONObject(body)
                val ok = j.has("ts") || j.has("wan_rx_bps")
                ok to if (ok) "OK" else "Unexpected response"
            }
        } catch (e: Exception) {
            false to (e.message ?: "Connection failed")
        }
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            arr.optString(i).takeIf { it.isNotEmpty() }?.let(out::add)
        }
        return out
    }

    /** Isolates text strictly Left-to-Right inside Arabic RTL layouts. */
    fun ltr(s: String): String = "\u2066$s\u2069"

    fun fmtBytes(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = bytes.coerceAtLeast(0).toDouble()
        var idx = 0
        while (v >= 1024.0 && idx < units.lastIndex) {
            v /= 1024.0
            idx++
        }
        val raw = if (idx == 0) "${v.toLong()} B"
        else String.format(Locale.US, "%.2f %s", v, units[idx])
        return ltr(raw)
    }

    fun fmtBytesCompact(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = bytes.coerceAtLeast(0).toDouble()
        var idx = 0
        while (v >= 1024.0 && idx < units.lastIndex) {
            v /= 1024.0
            idx++
        }
        val raw = when {
            idx == 0 -> "${v.toLong()} B"
            v >= 100.0 -> String.format(Locale.US, "%.0f %s", v, units[idx])
            v >= 10.0 -> String.format(Locale.US, "%.1f %s", v, units[idx])
            else -> String.format(Locale.US, "%.2f %s", v, units[idx])
        }
        return ltr(raw)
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

    /** Backend returns bytes/second (matching Web app.js fmtSpeed). */
    fun fmtSpeed(bytesPerSec: Long): String {
        val units = arrayOf("B/s", "KB/s", "MB/s", "GB/s")
        var v = bytesPerSec.coerceAtLeast(0).toDouble()
        var idx = 0
        while (v >= 1024.0 && idx < units.lastIndex) {
            v /= 1024.0
            idx++
        }
        val raw = if (idx == 0) "${v.toLong()} B/s"
        else String.format(Locale.US, "%.1f %s", v, units[idx])
        return ltr(raw)
    }

    fun fmtKbps(kbps: Int): String {
        if (kbps <= 0) return "∞"
        val raw = if (kbps >= 1024) {
            val m = kbps / 1024.0
            if (m % 1.0 == 0.0) "${m.toInt()}M" else String.format(Locale.US, "%.1fM", m)
        } else "${kbps}K"
        return ltr(raw)
    }
}
