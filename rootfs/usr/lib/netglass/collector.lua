#!/usr/bin/lua
-- NetGlass Background Collector Daemon for OpenWrt
-- Polls nlbwmon + hostapd ubus + /proc/net/dev every 30s with minimal RAM/CPU and zero flash wear.
-- Writes live/minutely/hourly data to /tmp/netglass (RAM) and syncs to persistent storage every 30 min.

package.path = "/usr/lib/netglass/?.lua;" .. package.path

local nixio = require "nixio"
local fs = require "nixio.fs"
local C = require "common"
local FW = require "firewall"

local FAST_TICK = 2          -- 2s zero-fork live sampler (/proc/net/dev + hostapd ubus)
local NLBW_TICK = 10         -- 10s nlbwmon accounting tick (minutely + hourly deltas)
local POLICY_TICK = 60       -- 60s quota & schedule enforcement check
local FLUSH_INTERVAL = 1800  -- 30 minutes
local TOPO_INTERVAL = 300    -- 5 minutes
local HOURLY_KEEP_DAYS = 120 -- Keep 4 full months of detailed hourly history, then roll up into monthly daily summaries
local RAM_RESTORE_DAYS = 3   -- Only pre-load last 3 days into /tmp RAM; older days are read directly from persistent storage

local data_dir, storage_type, storage_mount = C.ensure_dirs()
local last_rules_mtime = -1
local cached_rm_guard = nil

-- Copy helper (pure Lua, no shell)
local function copy_file(src, dst)
    local content = C.read_file(src)
    if not content then return false end
    return C.write_file_atomic(dst, content)
end

-- List directory files matching pattern
local function list_files(dir, pattern)
    local res = {}
    local iter = fs.dir(dir)
    if not iter then return res end
    for name in iter do
        if not pattern or name:match(pattern) then
            table.insert(res, name)
        end
    end
    table.sort(res)
    return res
end

-- Validate gzip file (non-empty and starts with 0x1f 0x8b magic) so a 0-byte/corrupt backup never breaks nlbwmon
local function is_valid_gzip(path)
    local st = fs.stat(path)
    if not st or not st.size or st.size < 20 then return false end
    local f = io.open(path, "rb")
    if not f then return false end
    local hdr = f:read(2)
    f:close()
    return hdr == "\31\139"
end

-- Restore recent persisted data into /tmp/netglass on boot
local function restore_from_persistent()
    data_dir, storage_type, storage_mount = C.ensure_dirs()

    -- Restore only the most recent hourly files into RAM (CGI reads older days directly from data_dir)
    local hfiles = list_files(data_dir .. "/hourly", "^%d%d%d%d%-%d%d%-%d%d%.tsv$")
    local start_idx = math.max(1, #hfiles - RAM_RESTORE_DAYS + 1)
    for i = start_idx, #hfiles do
        local fname = hfiles[i]
        if not fs.stat(C.TMP_DIR .. "/hourly/" .. fname) then
            copy_file(data_dir .. "/hourly/" .. fname, C.TMP_DIR .. "/hourly/" .. fname)
        end
    end

    -- Restore state.json & alerts.json if not in /tmp yet
    if not fs.stat(C.STATE_FILE) and fs.stat(data_dir .. "/state.json") then
        copy_file(data_dir .. "/state.json", C.STATE_FILE)
    end
    if not fs.stat(C.ALERTS_FILE) and fs.stat(data_dir .. "/alerts.json") then
        copy_file(data_dir .. "/alerts.json", C.ALERTS_FILE)
    end

    -- Purge any 0-byte or corrupt nlbwmon DB files before checking/restoring
    for _, fname in ipairs(list_files("/var/lib/nlbwmon", "%.db%.gz$")) do
        if not is_valid_gzip("/var/lib/nlbwmon/" .. fname) then
            fs.unlink("/var/lib/nlbwmon/" .. fname)
        end
    end

    -- Restore nlbwmon database if /var/lib/nlbwmon is empty (e.g., after reboot/power cut)
    local existing_nlbw = list_files("/var/lib/nlbwmon", "%.db%.gz$")
    if #existing_nlbw == 0 then
        local backups = list_files(data_dir .. "/nlbw_backup", "%.db%.gz$")
        local restored = 0
        if #backups > 0 then
            fs.mkdirr("/var/lib/nlbwmon")
            for _, fname in ipairs(backups) do
                local src = data_dir .. "/nlbw_backup/" .. fname
                if is_valid_gzip(src) then
                    copy_file(src, "/var/lib/nlbwmon/" .. fname)
                    restored = restored + 1
                else
                    fs.unlink(src)
                end
            end
            if restored > 0 then
                os.execute("/etc/init.d/nlbwmon restart >/dev/null 2>&1")
            end
        end
    end
end

-- Roll up hourly files older than HOURLY_KEEP_DAYS into daily/YYYY-MM.tsv
local function rollup_old_hourly(today_str)
    local y, m, d = today_str:match("^(%d+)%-(%d+)%-(%d+)$")
    if not y then return end
    local today_ts = os.time({ year = tonumber(y), month = tonumber(m), day = tonumber(d), hour = 12 })
    local cutoff_ts = today_ts - (HOURLY_KEEP_DAYS * 86400)

    local persist_hourly = data_dir .. "/hourly"
    local tmp_hourly = C.TMP_DIR .. "/hourly"
    for _, fname in ipairs(list_files(persist_hourly, "^%d%d%d%d%-%d%d%-%d%d%.tsv$")) do
        local fy, fm, fd = fname:match("^(%d+)%-(%d+)%-(%d+)%.tsv$")
        local fts = os.time({ year = tonumber(fy), month = tonumber(fm), day = tonumber(fd), hour = 12 })
        if fts and fts < cutoff_ts then
            local ym = fy .. "-" .. fm
            local daily_path = data_dir .. "/daily/" .. ym .. ".tsv"
            local agg = {}

            -- Load existing daily rollup for this month
            for _, cols in ipairs(C.read_tsv(daily_path)) do
                if #cols >= 7 then
                    local key = table.concat({ cols[1], cols[2], cols[3], cols[4], cols[5] }, "\t")
                    agg[key] = { rx = tonumber(cols[6]) or 0, tx = tonumber(cols[7]) or 0 }
                end
            end

            -- Merge this old day's hourly rows (replacing any previous entry for fd)
            local day_prefix = fd .. "\t"
            for k in pairs(agg) do
                if k:sub(1, #day_prefix) == day_prefix then
                    agg[k] = nil
                end
            end

            for _, cols in ipairs(C.read_tsv(persist_hourly .. "/" .. fname)) do
                if #cols >= 7 then
                    local key = table.concat({ fd, cols[2], cols[3], cols[4], cols[5] }, "\t")
                    if not agg[key] then agg[key] = { rx = 0, tx = 0 } end
                    agg[key].rx = agg[key].rx + (tonumber(cols[6]) or 0)
                    agg[key].tx = agg[key].tx + (tonumber(cols[7]) or 0)
                end
            end

            -- Write updated daily rollup
            local lines = {}
            for k, v in pairs(agg) do
                table.insert(lines, k .. "\t" .. tostring(math.floor(v.rx)) .. "\t" .. tostring(math.floor(v.tx)))
            end
            table.sort(lines)
            C.write_file_atomic(daily_path, table.concat(lines, "\n") .. (#lines > 0 and "\n" or ""))

            -- Remove rolled-up hourly file from tmp & persistent dir
            fs.unlink(tmp_hourly .. "/" .. fname)
            fs.unlink(persist_hourly .. "/" .. fname)
        end
    end

    -- Also prune old copies from /tmp RAM older than RAM_RESTORE_DAYS (kept safely on persistent storage)
    local ram_cutoff = today_ts - (RAM_RESTORE_DAYS * 86400)
    for _, fname in ipairs(list_files(tmp_hourly, "^%d%d%d%d%-%d%d%-%d%d%.tsv$")) do
        local fy, fm, fd = fname:match("^(%d+)%-(%d+)%-(%d+)%.tsv$")
        local fts = os.time({ year = tonumber(fy), month = tonumber(fm), day = tonumber(fd), hour = 12 })
        if fts and fts < ram_cutoff and fs.stat(persist_hourly .. "/" .. fname) then
            fs.unlink(tmp_hourly .. "/" .. fname)
        end
    end
end

-- Flush RAM data to persistent storage (Flash or USB)
local function flush_to_persistent(dirty_days)
    data_dir, storage_type, storage_mount = C.ensure_dirs()
    local today = os.date("%Y-%m-%d")

    -- Sync dirty hourly files (or all hourly files if dirty_days is nil)
    if dirty_days then
        for day_str in pairs(dirty_days) do
            local fname = day_str .. ".tsv"
            local src = C.TMP_DIR .. "/hourly/" .. fname
            if fs.stat(src) then
                copy_file(src, data_dir .. "/hourly/" .. fname)
            end
        end
    else
        for _, fname in ipairs(list_files(C.TMP_DIR .. "/hourly", "^%d%d%d%d%-%d%d%-%d%d%.tsv$")) do
            copy_file(C.TMP_DIR .. "/hourly/" .. fname, data_dir .. "/hourly/" .. fname)
        end
    end

    -- Sync daily files
    for _, fname in ipairs(list_files(C.TMP_DIR .. "/daily", "^%d%d%d%d%-%d%d%.tsv$")) do
        copy_file(C.TMP_DIR .. "/daily/" .. fname, data_dir .. "/daily/" .. fname)
    end

    -- Sync state.json & alerts.json
    if fs.stat(C.STATE_FILE) then
        copy_file(C.STATE_FILE, data_dir .. "/state.json")
    end
    if fs.stat(C.ALERTS_FILE) then
        copy_file(C.ALERTS_FILE, data_dir .. "/alerts.json")
    end

    -- Check internal flash capacity and alert if > 80% full
    if storage_type == "flash" then
        local finfo = C.get_fs_info(storage_mount)
        if finfo and finfo.use_pct and finfo.use_pct >= 80 then
            C.append_alert({
                type = "low_storage",
                use_pct = finfo.use_pct,
                avail_kb = finfo.avail_kb,
            })
        end
    end

    -- Rollup old hourly files
    rollup_old_hourly(today)

    -- Backup nlbwmon compressed monthly DB (~3 KB) so monthly data survives reboots
    os.execute("nlbw -c commit >/dev/null 2>&1")
    for _, fname in ipairs(list_files("/var/lib/nlbwmon", "%.db%.gz$")) do
        local src = "/var/lib/nlbwmon/" .. fname
        if is_valid_gzip(src) then
            copy_file(src, data_dir .. "/nlbw_backup/" .. fname)
        end
    end
end

-- If invoked with --flush, flush immediately and exit
if arg and arg[1] == "--flush" then
    flush_to_persistent(nil)
    os.exit(0)
end

-- Main daemon state
restore_from_persistent()

local state = C.read_json(C.STATE_FILE) or {}
state.prev_nlbw = state.prev_nlbw or nil          -- key "mac|ip" -> { rx, tx }
state.mac_net_ssid = state.mac_net_ssid or {}     -- key "mac|net" -> { ssid, band }
state.last_seen = state.last_seen or {}           -- mac -> epoch
local init_known = (state.known_macs == nil)
state.known_macs = state.known_macs or {}
if init_known then
    for m in pairs(state.last_seen) do state.known_macs[m] = true end
end
local router_macs = C.get_router_macs()
local last_policy_ts = 0

-- In-memory hourly table for currently loaded day
local loaded_day = nil
local hourly_map = {} -- key "HH\tmac\tip\tnet\tssid" -> { rx, tx }

local function load_day_hourly(day_str)
    if loaded_day == day_str then return end
    loaded_day = day_str
    hourly_map = {}
    local path = C.TMP_DIR .. "/hourly/" .. day_str .. ".tsv"
    for _, cols in ipairs(C.read_tsv(path)) do
        if #cols >= 7 then
            local key = table.concat({ cols[1], cols[2], cols[3], cols[4], cols[5] }, "\t")
            hourly_map[key] = {
                rx = tonumber(cols[6]) or 0,
                tx = tonumber(cols[7]) or 0,
            }
        end
    end
end

local function save_day_hourly(day_str)
    local lines = {}
    for k, v in pairs(hourly_map) do
        if v.rx > 0 or v.tx > 0 then
            table.insert(lines, k .. "\t" .. tostring(math.floor(v.rx)) .. "\t" .. tostring(math.floor(v.tx)))
        end
    end
    table.sort(lines)
    C.write_file_atomic(C.TMP_DIR .. "/hourly/" .. day_str .. ".tsv", table.concat(lines, "\n") .. (#lines > 0 and "\n" or ""))
end

-- In-memory minutely ring buffer (last 65 minutes)
local minutely_rows = {}
do
    local cutoff = math.floor(os.time() / 60) - 65
    for _, cols in ipairs(C.read_tsv(C.MINUTELY_FILE)) do
        local emin = tonumber(cols[1])
        if emin and emin >= cutoff and #cols >= 7 then
            table.insert(minutely_rows, {
                min = emin,
                mac = cols[2],
                ip = cols[3],
                net = cols[4],
                ssid = cols[5],
                rx = tonumber(cols[6]) or 0,
                tx = tonumber(cols[7]) or 0,
            })
        end
    end
end

-- In-memory speed ring buffer (last 60 samples)
local speed_ring = {}
local prev_dev_bytes = C.get_net_dev_bytes()
local prev_dev_ts = os.time()
local prev_client_bytes = {} -- mac -> { rx, tx }

local topo = C.discover_topology()
local last_topo_ts = os.time()
local last_nlbw_ts = 0
local last_flush_ts = os.time()
local dirty_days = {}
local nlbw_rates_fallback = {} -- mac -> { rx_bps, tx_bps } for wired clients

-- Resolve best SSID name for (mac, ip, net)
local function resolve_ssid(mac, net, online_wifi, arp, topo_ref)
    local w = online_wifi[mac]
    if w and w.network == net then
        state.mac_net_ssid[mac .. "|" .. net] = { ssid = w.ssid, band = w.band }
        return w.ssid, w.band
    end

    -- Check remembered SSID for this (mac, net)
    local cached = state.mac_net_ssid[mac .. "|" .. net]
    if cached and cached.ssid then
        return cached.ssid, cached.band or ""
    end

    -- If ARP shows device on a bridge that has wired port and it's not on Wi-Fi right now
    local net_info = topo_ref.lan_nets[net]
    if net_info and #net_info.ssids == 0 then
        return "LAN", "Ethernet"
    end

    -- If not currently connected to Wi-Fi and never seen on specific SSID yet, label by network group
    if net_info and net_info.short_label then
        return net_info.short_label .. " (" .. net .. ")", ""
    end
    return net, ""
end

local function do_tick(force_nlbw)
    local now = os.time()
    local day_str = os.date("%Y-%m-%d", now)
    local hour_str = os.date("%H", now)
    local epoch_min = math.floor(now / 60)

    if now - last_topo_ts >= TOPO_INTERVAL then
        topo = C.discover_topology()
        last_topo_ts = now
    end

    -- Fast 2s zero-fork telemetry: hostapd ubus + /proc/net/dev
    local online_wifi = C.get_online_wifi(topo)
    local dev_bytes = C.get_net_dev_bytes()

    local dt = math.max(1, now - prev_dev_ts)

    -- Compute real-time per-Wi-Fi-client speeds directly from hostapd byte counters
    local dev_live_rates = {}
    local next_client_bytes = {}
    for mac, w in pairs(online_wifi) do
        if not state.known_macs[mac] and not router_macs[mac] then
            state.known_macs[mac] = true
            if not init_known then
                local hosts, aliases = C.get_hostnames_and_aliases()
                local a = aliases[mac]
                local dname = (type(a) == "table" and a.name) or hosts[mac] or mac:upper()
                C.append_alert({
                    type = "new_device",
                    mac = mac,
                    name = dname,
                    ssid = w.ssid,
                    network = w.network,
                    band = w.band,
                    random = C.is_random_mac(mac),
                })
            end
        end
        state.last_seen[mac] = now
        state.mac_net_ssid[mac .. "|" .. w.network] = { ssid = w.ssid, band = w.band }
        local crx = w.client_rx_bytes or 0
        local ctx = w.client_tx_bytes or 0
        next_client_bytes[mac] = { rx = crx, tx = ctx }
        local prev = prev_client_bytes[mac]
        if prev then
            local drx = crx >= prev.rx and (crx - prev.rx) or 0
            local dtx = ctx >= prev.tx and (ctx - prev.tx) or 0
            dev_live_rates[mac] = {
                rx_bps = math.floor(drx / dt),
                tx_bps = math.floor(dtx / dt),
            }
        else
            dev_live_rates[mac] = { rx_bps = 0, tx_bps = 0 }
        end
    end
    prev_client_bytes = next_client_bytes

    -- Merge fallback rates for wired/non-Wi-Fi clients from last nlbw tick
    for mac, r in pairs(nlbw_rates_fallback) do
        if not dev_live_rates[mac] then
            dev_live_rates[mac] = r
        end
    end

    -- Compute interface live speeds (bytes/sec)
    local iface_rates = {}
    for ifname, curr in pairs(dev_bytes) do
        local prev = prev_dev_bytes[ifname]
        if prev then
            local drx = curr.rx >= prev.rx and (curr.rx - prev.rx) or 0
            local dtx = curr.tx >= prev.tx and (curr.tx - prev.tx) or 0
            iface_rates[ifname] = {
                rx_bps = math.floor(drx / dt),
                tx_bps = math.floor(dtx / dt),
            }
        else
            iface_rates[ifname] = { rx_bps = 0, tx_bps = 0 }
        end
    end
    prev_dev_bytes = dev_bytes
    prev_dev_ts = now

    -- Track total WAN live speed (sum of active WAN devices)
    local wan_rx_bps, wan_tx_bps = 0, 0
    local wan_speeds = {}
    for wname, winfo in pairs(topo.wan_nets) do
        local r = iface_rates[winfo.device] or { rx_bps = 0, tx_bps = 0 }
        wan_speeds[wname] = {
            name = wname,
            device = winfo.device,
            up = winfo.up,
            rx_bps = r.rx_bps,
            tx_bps = r.tx_bps,
        }
        if winfo.up then
            wan_rx_bps = wan_rx_bps + r.rx_bps
            wan_tx_bps = wan_tx_bps + r.tx_bps
        end
    end

    -- Append to speed ring buffer (last 60 live samples)
    table.insert(speed_ring, {
        ts = now,
        rx_bps = wan_rx_bps,
        tx_bps = wan_tx_bps,
    })
    while #speed_ring > 60 do
        table.remove(speed_ring, 1)
    end
    local sp_lines = {}
    for _, s in ipairs(speed_ring) do
        table.insert(sp_lines, tostring(s.ts) .. "\t" .. tostring(s.rx_bps) .. "\t" .. tostring(s.tx_bps))
    end
    C.write_file_atomic(C.SPEED_FILE, table.concat(sp_lines, "\n") .. "\n")

    -- Run nlbwmon accounting every NLBW_TICK (10s)
    if force_nlbw or (now - last_nlbw_ts >= NLBW_TICK) then
        local ndt = last_nlbw_ts > 0 and math.max(1, now - last_nlbw_ts) or NLBW_TICK
        last_nlbw_ts = now

        load_day_hourly(day_str)
        local arp = C.get_arp_table()
        local nlbw = C.query_nlbw("ip,mac")

        local is_first_baseline = (state.prev_nlbw == nil)
        local next_prev = {}
        local hourly_changed = false
        local minutely_added = {}
        local new_fallback = {}

        if nlbw and nlbw.data then
            local col = {}
            for i, cname in ipairs(nlbw.columns or {}) do col[cname] = i end
            local i_mac = col["mac"] or 1
            local i_ip  = col["ip"] or 2
            local i_rx  = col["rx_bytes"] or 4
            local i_tx  = col["tx_bytes"] or 6

            for _, row in ipairs(nlbw.data) do
                local mac = (row[i_mac] or ""):lower()
                local ip = row[i_ip] or ""
                local rx = tonumber(row[i_rx]) or 0
                local tx = tonumber(row[i_tx]) or 0

                if mac ~= "" and mac ~= "00:00:00:00:00:00" and ip ~= "" then
                    local k = mac .. "|" .. ip
                    next_prev[k] = { rx = rx, tx = tx }

                    if not is_first_baseline then
                        local prev = state.prev_nlbw[k]
                        local drx, dtx = 0, 0
                        if prev then
                            if rx >= prev.rx then
                                drx = rx - prev.rx
                            elseif rx < 52428800 then
                                drx = rx
                            end
                            if tx >= prev.tx then
                                dtx = tx - prev.tx
                            elseif tx < 52428800 then
                                dtx = tx
                            end
                        else
                            drx = rx < 52428800 and rx or 0
                            dtx = tx < 52428800 and tx or 0
                        end

                        if drx > 5000000000 then drx = 0 end
                        if dtx > 5000000000 then dtx = 0 end

                        if drx > 0 or dtx > 0 then
                            state.last_seen[mac] = now
                            local net = C.ip_to_network(ip, topo)
                            local ssid = resolve_ssid(mac, net, online_wifi, arp, topo)

                            -- Hourly aggregation
                            local hkey = table.concat({ hour_str, mac, ip, net, ssid }, "\t")
                            if not hourly_map[hkey] then hourly_map[hkey] = { rx = 0, tx = 0 } end
                            hourly_map[hkey].rx = hourly_map[hkey].rx + drx
                            hourly_map[hkey].tx = hourly_map[hkey].tx + dtx
                            hourly_changed = true
                            dirty_days[day_str] = true

                            -- Minutely aggregation
                            local mkey = table.concat({ mac, ip, net, ssid }, "\t")
                            if not minutely_added[mkey] then
                                minutely_added[mkey] = { mac = mac, ip = ip, net = net, ssid = ssid, rx = 0, tx = 0 }
                            end
                            minutely_added[mkey].rx = minutely_added[mkey].rx + drx
                            minutely_added[mkey].tx = minutely_added[mkey].tx + dtx

                            if not new_fallback[mac] then new_fallback[mac] = { rx_bps = 0, tx_bps = 0 } end
                            new_fallback[mac].rx_bps = new_fallback[mac].rx_bps + math.floor(drx / ndt)
                            new_fallback[mac].tx_bps = new_fallback[mac].tx_bps + math.floor(dtx / ndt)
                        end
                    end
                end
            end

            state.prev_nlbw = next_prev
            nlbw_rates_fallback = new_fallback
            for mac, r in pairs(nlbw_rates_fallback) do
                if not dev_live_rates[mac] then dev_live_rates[mac] = r end
            end
        end

        if hourly_changed then
            save_day_hourly(day_str)
        end

        -- Merge minutely additions & prune > 62 min old
        local min_cutoff = epoch_min - 62
        local kept = {}
        local idx_cur = {}
        for _, r in ipairs(minutely_rows) do
            if r.min >= min_cutoff then
                table.insert(kept, r)
                if r.min == epoch_min then
                    local mkey = table.concat({ r.mac, r.ip, r.net, r.ssid }, "\t")
                    idx_cur[mkey] = r
                end
            end
        end
        for mkey, add in pairs(minutely_added) do
            local ex = idx_cur[mkey]
            if ex then
                ex.rx = ex.rx + add.rx
                ex.tx = ex.tx + add.tx
            else
                table.insert(kept, {
                    min = epoch_min,
                    mac = add.mac,
                    ip = add.ip,
                    net = add.net,
                    ssid = add.ssid,
                    rx = add.rx,
                    tx = add.tx,
                })
            end
        end
        minutely_rows = kept
        local mlines = {}
        for _, r in ipairs(minutely_rows) do
            table.insert(mlines, table.concat({
                tostring(r.min), r.mac, r.ip, r.net, r.ssid,
                tostring(math.floor(r.rx)), tostring(math.floor(r.tx))
            }, "\t"))
        end
        C.write_file_atomic(C.MINUTELY_FILE, table.concat(mlines, "\n") .. (#mlines > 0 and "\n" or ""))
        C.write_json(C.STATE_FILE, state)
    end

    -- Always write fresh live.json in RAM (every 2s!)
    C.write_json(C.LIVE_FILE, {
        ts = now,
        wan_rx_bps = wan_rx_bps,
        wan_tx_bps = wan_tx_bps,
        wan_speeds = wan_speeds,
        iface_rates = iface_rates,
        dev_live_rates = dev_live_rates,
        online_wifi = online_wifi,
        mac_net_ssid = state.mac_net_ssid,
        last_seen = state.last_seen,
        storage_type = storage_type,
        storage_mount = storage_mount,
        data_dir = data_dir,
    })

    init_known = false

    -- Fallback enforcement for Randomized MAC Wi-Fi Guard on routers without ucode/macguard daemon
    local rstat = fs.stat(C.RULES_FILE)
    local rmtime = rstat and rstat.mtime or 0
    if rmtime ~= last_rules_mtime then
        last_rules_mtime = rmtime
        cached_rm_guard = FW.get_random_mac_guard()
    end
    if cached_rm_guard and cached_rm_guard.enabled then
        local mstats = C.read_json(C.TMP_DIR .. "/macguard_stats.json")
        local daemon_fresh = type(mstats) == "table" and mstats.running == true and (now - (tonumber(mstats.ts) or 0)) < 30
        if not daemon_fresh then
            local tnet = cached_rm_guard.network or "all"
            for mac, w in pairs(online_wifi) do
                if C.is_random_mac(mac) and w.ifname and (tnet == "all" or w.network == tnet) then
                    local ok_u, umod = pcall(require, "ubus")
                    if ok_u then
                        local uconn = umod.connect()
                        if uconn then
                            uconn:call("hostapd." .. w.ifname, "del_client", {
                                addr = mac,
                                reason = 5,
                                deauth = true,
                                ban_time = 20000,
                            })
                            uconn:close()
                        end
                    end
                end
            end
        end
    end

    -- Evaluate data quotas & time schedules every 60s
    if force_nlbw or (now - last_policy_ts >= POLICY_TICK) then
        last_policy_ts = now
        local dyn, policy_changed = FW.evaluate_dynamic_rules(true)
        if policy_changed then
            FW.apply(dyn)
        end
    end

    -- Check manual flush signal or periodic flush (every 30 min)
    local manual_flush = fs.stat(C.TMP_DIR .. "/.flush") ~= nil
    if manual_flush then fs.unlink(C.TMP_DIR .. "/.flush") end

    if manual_flush or (now - last_flush_ts >= FLUSH_INTERVAL) then
        flush_to_persistent(manual_flush and nil or dirty_days)
        dirty_days = {}
        last_flush_ts = now
    end
end

-- Support --once mode for quick initialization/testing
if arg and arg[1] == "--once" then
    do_tick(true)
    flush_to_persistent(nil)
    os.exit(0)
end

-- Continuous daemon loop (2s fast live loop, 10s nlbwmon accounting)
while true do
    local ok, err = pcall(do_tick, false)
    if not ok then
        local f = io.open(C.TMP_DIR .. "/error.log", "a")
        if f then
            f:write(os.date("%Y-%m-%d %H:%M:%S ") .. tostring(err) .. "\n")
            f:close()
        end
    end
    nixio.nanosleep(FAST_TICK, 0)
end
