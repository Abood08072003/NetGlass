-- NetGlass Common Library for OpenWrt (Lua 5.1)
-- Dynamic network/SSID discovery, storage helpers, DHCP/alias resolution, nlbwmon & ubus wrappers.

local nixio = require "nixio"
local fs = require "nixio.fs"
local jsonc = require "luci.jsonc"
local ubus_mod = require "ubus"

local M = {}

M.TMP_DIR = "/tmp/netglass"
M.ETC_DIR = "/etc/netglass"
M.ALIASES_FILE = "/etc/netglass/aliases.json"
M.RULES_FILE = "/etc/netglass/rules.json"
M.STATE_FILE = "/tmp/netglass/state.json"
M.LIVE_FILE = "/tmp/netglass/live.json"
M.MINUTELY_FILE = "/tmp/netglass/minutely.tsv"
M.SPEED_FILE = "/tmp/netglass/speed_ring.tsv"
M.ALERTS_FILE = "/tmp/netglass/alerts.json"
M.DYNAMIC_STATE_FILE = "/tmp/netglass/dynamic_state.json"

-- Detect persistent storage directory: prefers mounted USB drive (/mnt/* backed by /dev/sd*),
-- falls back cleanly to /etc/netglass/data on internal flash.
function M.get_data_dir()
    local usb_mount = nil
    local f = io.open("/proc/mounts", "r")
    if f then
        for line in f:lines() do
            local dev, mnt, fstype, opts = line:match("^(%S+)%s+(%S+)%s+(%S+)%s+(%S+)")
            if dev and dev:match("^/dev/sd") and mnt and mnt:match("^/mnt/") then
                if opts and opts:match("rw") then
                    usb_mount = mnt
                    break
                end
            end
        end
        f:close()
    end
    if usb_mount then
        local dir = usb_mount .. "/netglass"
        if fs.stat(dir) or fs.mkdirr(dir) then
            return dir, "usb", usb_mount
        end
    end
    local dir = M.ETC_DIR .. "/data"
    fs.mkdirr(dir)
    return dir, "flash", "/overlay"
end

function M.ensure_dirs()
    fs.mkdirr(M.TMP_DIR .. "/hourly")
    fs.mkdirr(M.TMP_DIR .. "/daily")
    fs.mkdirr(M.ETC_DIR)
    local data_dir = M.get_data_dir()
    fs.mkdirr(data_dir .. "/hourly")
    fs.mkdirr(data_dir .. "/daily")
    fs.mkdirr(data_dir .. "/nlbw_backup")
    return data_dir
end

function M.read_file(path)
    local f = io.open(path, "r")
    if not f then return nil end
    local c = f:read("*a")
    f:close()
    return c
end

function M.write_file_atomic(path, content)
    local tmp = path .. ".tmp." .. tostring(nixio.getpid())
    local f = io.open(tmp, "w")
    if not f then return false end
    f:write(content)
    f:close()
    os.rename(tmp, path)
    return true
end

function M.read_json(path)
    local raw = M.read_file(path)
    if not raw or raw == "" then return nil end
    return jsonc.parse(raw)
end

function M.write_json(path, tbl)
    local ok, encoded = pcall(jsonc.stringify, tbl)
    if not ok or not encoded then return false end
    return M.write_file_atomic(path, encoded)
end

-- Pure-Lua IPv4 string to unsigned 32-bit number (IEEE-754 double safe)
function M.ip_to_num(ip)
    if not ip then return nil end
    local a, b, c, d = ip:match("^(%d+)%.(%d+)%.(%d+)%.(%d+)$")
    if not a then return nil end
    a, b, c, d = tonumber(a), tonumber(b), tonumber(c), tonumber(d)
    if a > 255 or b > 255 or c > 255 or d > 255 then return nil end
    return ((a * 256 + b) * 256 + c) * 256 + d
end

function M.ip_in_cidr(ip_num, net_num, mask_bits)
    if not ip_num or not net_num or not mask_bits then return false end
    if mask_bits <= 0 then return true end
    if mask_bits >= 32 then return ip_num == net_num end
    local div = 2 ^ (32 - mask_bits)
    return math.floor(ip_num / div) == math.floor(net_num / div)
end

-- Discover all logical networks, subnets, WAN interfaces, and Wi-Fi SSIDs dynamically via ubus
function M.discover_topology()
    local topo = {
        lan_nets = {},    -- name -> { name, device, subnet_ip, mask, net_num, cidr, ssids = {}, label }
        wan_nets = {},    -- name -> { name, device, up, ip }
        wifi_ifaces = {}, -- ifname -> { ifname, ssid, band, channel, network, radio }
        ssid_map = {},    -- ssid -> { ssid, band, ifname, network }
    }

    local conn = ubus_mod.connect()
    if not conn then return topo end

    -- 1. Logical interfaces (LANs & WANs)
    local dump = conn:call("network.interface", "dump", {})
    if dump and dump.interface then
        for _, iface in ipairs(dump.interface) do
            local name = iface.interface
            local dev = iface.l3_device or iface.device
            if name and name ~= "loopback" then
                local proto = iface.proto or ""
                local ipv4 = iface["ipv4-address"] and iface["ipv4-address"][1]
                local is_wan = false
                if name:lower():match("^wan") or proto == "pppoe" or proto == "dhcp" then
                    -- Check if it has a default route
                    if iface.route then
                        for _, r in ipairs(iface.route) do
                            if r.target == "0.0.0.0" and r.mask == 0 then
                                is_wan = true
                                break
                            end
                        end
                    end
                    if name:lower():match("^wan") then is_wan = true end
                end

                if is_wan then
                    topo.wan_nets[name] = {
                        name = name,
                        device = dev or "",
                        up = iface.up and true or false,
                        ip = ipv4 and ipv4.address or "",
                        proto = proto,
                    }
                elseif ipv4 and ipv4.address and ipv4.mask then
                    local ip_num = M.ip_to_num(ipv4.address)
                    local mask = tonumber(ipv4.mask) or 24
                    local div = 2 ^ (32 - mask)
                    local net_num = math.floor(ip_num / div) * div
                    topo.lan_nets[name] = {
                        name = name,
                        device = dev or "",
                        ip = ipv4.address,
                        mask = mask,
                        net_num = net_num,
                        cidr = ipv4.address:gsub("%.%d+$", ".0") .. "/" .. tostring(mask),
                        ssids = {},
                        label = name,
                    }
                end
            end
        end
    end

    -- 2. Wireless radios & SSIDs (NEVER reading/exposing wifi keys!)
    local wstatus = conn:call("network.wireless", "status", {})
    if wstatus then
        for radio_name, radio in pairs(wstatus) do
            local cfg = radio.config or {}
            local band_raw = (cfg.band or ""):lower()
            local channel = tonumber(cfg.channel) or 0
            local band = "2.4GHz"
            if band_raw == "5g" or band_raw == "5ghz" or channel > 14 then
                band = "5GHz"
            elseif band_raw == "6g" or band_raw == "6ghz" then
                band = "6GHz"
            end

            if radio.interfaces then
                for _, wiface in ipairs(radio.interfaces) do
                    local ifname = wiface.ifname
                    local wcfg = wiface.config or {}
                    local ssid = wcfg.ssid
                    local net_list = wcfg.network
                    local net_name = (type(net_list) == "table" and net_list[1]) or (type(net_list) == "string" and net_list) or "lan"
                    if ifname and ssid and wcfg.mode == "ap" then
                        topo.wifi_ifaces[ifname] = {
                            ifname = ifname,
                            ssid = ssid,
                            band = band,
                            channel = channel,
                            network = net_name,
                            radio = radio_name,
                        }
                        topo.ssid_map[ssid] = {
                            ssid = ssid,
                            band = band,
                            ifname = ifname,
                            network = net_name,
                        }
                        if topo.lan_nets[net_name] then
                            table.insert(topo.lan_nets[net_name].ssids, {
                                ssid = ssid,
                                band = band,
                                ifname = ifname,
                            })
                        end
                    end
                end
            end
        end
    end

    -- Build clean human-readable labels for each logical LAN network from its SSIDs
    for net_name, net in pairs(topo.lan_nets) do
        if #net.ssids > 0 then
            table.sort(net.ssids, function(a, b) return a.ssid < b.ssid end)
            local names = {}
            for _, s in ipairs(net.ssids) do
                table.insert(names, s.ssid)
            end
            net.label = table.concat(names, " / ") .. " (" .. net_name .. ")"
            net.short_label = net.ssids[1].ssid
        else
            net.label = net_name
            net.short_label = net_name
        end
    end

    conn:close()
    return topo
end

-- Map an IPv4 or IPv6 address to its logical LAN network name
function M.ip_to_network(ip, topo)
    if not ip then return "other" end
    local ip_num = M.ip_to_num(ip)
    if ip_num then
        for net_name, net in pairs(topo.lan_nets) do
            if M.ip_in_cidr(ip_num, net.net_num, net.mask) then
                return net_name
            end
        end
        return "other"
    end
    -- IPv6 local addresses default to primary lan if present
    if ip:find(":", 1, true) and topo.lan_nets["lan"] then
        return "lan"
    end
    return "other"
end

-- Query currently connected Wi-Fi stations via hostapd ubus (zero fork overhead)
function M.get_online_wifi(topo)
    local clients = {} -- mac_lower -> { ifname, ssid, band, network, signal, rx_mbps, tx_mbps, freq }
    local conn = ubus_mod.connect()
    if not conn then return clients end

    for ifname, winfo in pairs(topo.wifi_ifaces) do
        local res = conn:call("hostapd." .. ifname, "get_clients", {})
        if res and res.clients then
            local freq = tonumber(res.freq) or 0
            local band = winfo.band
            if freq >= 5000 then band = "5GHz" elseif freq > 0 then band = "2.4GHz" end
            for mac, info in pairs(res.clients) do
                local m = mac:lower()
                local rate = info.rate or {}
                local b = info.bytes or {}
                local rx_raw = tonumber(rate.rx) or 0
                local tx_raw = tonumber(rate.tx) or 0
                -- OpenWrt 25.12+ hostapd reports rate in bps; 21.02 reported kbps
                local rx_div = (rx_raw >= 1000000) and 1000000 or 1000
                local tx_div = (tx_raw >= 1000000) and 1000000 or 1000
                clients[m] = {
                    ifname = ifname,
                    ssid = winfo.ssid,
                    band = band,
                    network = winfo.network,
                    signal = tonumber(info.signal) or 0,
                    rx_mbps = math.floor((rx_raw / rx_div) * 10 + 0.5) / 10,
                    tx_mbps = math.floor((tx_raw / tx_div) * 10 + 0.5) / 10,
                    -- AP tx = client download, AP rx = client upload
                    client_rx_bytes = tonumber(b.tx) or 0,
                    client_tx_bytes = tonumber(b.rx) or 0,
                    freq = freq,
                    authorized = info.authorized and true or false,
                }
            end
        end
    end

    conn:close()
    return clients
end

-- Read active ARP entries (flags 0x2 = reachable/completed)
function M.get_arp_table()
    local arp = {} -- mac_lower -> { ip, dev, reachable }
    local ip_mac = {}
    local f = io.open("/proc/net/arp", "r")
    if not f then return arp, ip_mac end
    local first = true
    for line in f:lines() do
        if first then
            first = false
        else
            local ip, _, flags, mac, _, dev = line:match("^(%S+)%s+(%S+)%s+(%S+)%s+(%S+)%s+(%S+)%s+(%S+)")
            if ip and mac and mac ~= "00:00:00:00:00:00" then
                local m = mac:lower()
                local reach = (flags == "0x2")
                if not arp[m] or reach then
                    arp[m] = { ip = ip, dev = dev, reachable = reach }
                end
                ip_mac[ip] = m
            end
        end
    end
    f:close()
    return arp, ip_mac
end

-- Read DHCP leases + /etc/ethers + UCI static leases + user aliases
function M.get_hostnames_and_aliases()
    local hosts = {} -- mac_lower -> hostname
    local ips = {}   -- mac_lower -> last_ip

    -- 1. /tmp/dhcp.leases
    local f = io.open("/tmp/dhcp.leases", "r")
    if f then
        for line in f:lines() do
            local _, mac, ip, host = line:match("^(%S+)%s+(%S+)%s+(%S+)%s+(%S+)")
            if mac then
                local m = mac:lower()
                if host and host ~= "*" and host ~= "" then
                    hosts[m] = host
                end
                if ip then ips[m] = ip end
            end
        end
        f:close()
    end

    -- 2. User aliases (/etc/netglass/aliases.json)
    local aliases = M.read_json(M.ALIASES_FILE) or {}

    return hosts, aliases, ips
end

-- Guess device icon type from hostname / alias
function M.guess_icon(name, mac)
    local n = (name or ""):lower()
    if n:match("iphone") or n:match("ipad") or n:match("galaxy") or n:match("s2%d") or n:match("note%d")
       or n:match("pixel") or n:match("redmi") or n:match("poco") or n:match("xiaomi") or n:match("huawei")
       or n:match("oppo") or n:match("vivo") or n:match("oneplus") or n:match("thinq") or n:match("v60")
       or n:match("phone") or n:match("android") or n:match("mobile") or n:match("ultra") then
        return "phone"
    elseif n:match("macbook") or n:match("laptop") or n:match("desktop") or n:match("pc") or n:match("thinkpad")
           or n:match("windows") or n:match("ubuntu") or n:match("linux") or n:match("dell") or n:match("hp") then
        return "laptop"
    elseif n:match("tv") or n:match("roku") or n:match("chromecast") or n:match("fire") or n:match("appletv")
           or n:match("playstation") or n:match("xbox") or n:match("ps4") or n:match("ps5") or n:match("mi%-box") then
        return "tv"
    elseif n:match("ac") or n:match("mxchip") or n:match("esp") or n:match("tuya") or n:match("shelly")
           or n:match("cam") or n:match("bulb") or n:match("plug") or n:match("printer") or n:match("smart") then
        return "iot"
    end
    return "device"
end

-- Read /proc/net/dev interface byte counters
function M.get_net_dev_bytes()
    local devs = {}
    local f = io.open("/proc/net/dev", "r")
    if not f then return devs end
    local idx = 0
    for line in f:lines() do
        idx = idx + 1
        if idx > 2 then
            local name, rest = line:match("^%s*([^:]+):%s*(.+)$")
            if name and rest then
                local nums = {}
                for v in rest:gmatch("%S+") do
                    table.insert(nums, tonumber(v) or 0)
                end
                if #nums >= 9 then
                    devs[name] = { rx = nums[1], tx = nums[9] }
                end
            end
        end
    end
    f:close()
    return devs
end

-- Query nlbwmon JSON output safely (fixed command, no user input)
function M.query_nlbw(group_by)
    local allowed = {
        ["ip,mac"] = true,
        ["mac,ip,layer7"] = true,
        ["mac,ip,proto,port"] = true,
    }
    local g = allowed[group_by] and group_by or "ip,mac"
    local p = io.popen("nlbw -c json -g " .. g .. " 2>/dev/null", "r")
    if not p then return nil end
    local raw = p:read("*a")
    p:close()
    if not raw or raw == "" then return nil end
    return jsonc.parse(raw)
end

-- Parse a TSV file safely
function M.read_tsv(path)
    local rows = {}
    local f = io.open(path, "r")
    if not f then return rows end
    for line in f:lines() do
        if line ~= "" then
            local cols = {}
            local start = 1
            while true do
                local pos = line:find("\t", start, true)
                if not pos then
                    table.insert(cols, line:sub(start))
                    break
                end
                table.insert(cols, line:sub(start, pos - 1))
                start = pos + 1
            end
            table.insert(rows, cols)
        end
    end
    f:close()
    return rows
end

-- Get free space in KB on a path using df
function M.get_fs_info(path)
    local p = io.popen("df -k " .. path .. " 2>/dev/null | tail -n 1", "r")
    if not p then return nil end
    local line = p:read("*l")
    p:close()
    if not line then return nil end
    local _, total_kb, used_kb, avail_kb, pct = line:match("^(%S+)%s+(%d+)%s+(%d+)%s+(%d+)%s+(%d+)%%")
    if not total_kb then return nil end
    return {
        total_kb = tonumber(total_kb),
        used_kb = tonumber(used_kb),
        avail_kb = tonumber(avail_kb),
        use_pct = tonumber(pct),
    }
end

-- Validate MAC address format
function M.is_valid_mac(mac)
    if type(mac) ~= "string" then return false end
    return mac:lower():match("^[0-9a-f][0-9a-f]:[0-9a-f][0-9a-f]:[0-9a-f][0-9a-f]:[0-9a-f][0-9a-f]:[0-9a-f][0-9a-f]:[0-9a-f][0-9a-f]$") ~= nil
end

-- IEEE 802 locally-administered bit check (2nd hex nibble in {2,6,a,e} => Randomized / Private MAC)
function M.is_random_mac(mac)
    if type(mac) ~= "string" or #mac < 2 then return false end
    local c = mac:sub(2, 2):lower()
    return c == "2" or c == "6" or c == "a" or c == "e"
end

-- Dynamically discover all MAC addresses belonging to the router's own interfaces
function M.get_router_macs()
    local own = {
        ["00:00:00:00:00:00"] = true,
        ["00:00:00:00:00:01"] = true,
        ["ff:ff:ff:ff:ff:ff"] = true,
    }
    local iter = fs.dir("/sys/class/net")
    if iter then
        for ifname in iter do
            local addr = M.read_file("/sys/class/net/" .. ifname .. "/address")
            if addr then
                addr = addr:gsub("%s+", ""):lower()
                if M.is_valid_mac(addr) then
                    own[addr] = true
                end
            end
        end
    end
    return own
end

-- Resolve a unified device grouping key for a MAC address:
-- 1. Explicit merge group (aliases[mac].group)
-- 2. Same custom alias name (aliases[mac].name -> allows merging simply by naming two MACs identically!)
-- 3. Same non-generic DHCP hostname (auto-merges a phone that uses different random MACs on 2.4G/5G/LAN2)
-- 4. Otherwise, standalone MAC
local GENERIC_HOSTS = {
    ["*"] = true, ["localhost"] = true, ["unknown"] = true, ["android"] = true,
    ["iphone"] = true, ["ipad"] = true, ["galaxy"] = true, ["phone"] = true,
    ["desktop"] = true, ["laptop"] = true, ["windows"] = true, ["openwrt"] = true,
}

function M.resolve_device_key(mac, hosts, aliases)
    local m = mac:lower()
    local a = aliases and aliases[m]
    if type(a) == "table" then
        if a.group and a.group ~= "" then
            return "grp:" .. a.group
        end
        if a.name and a.name ~= "" then
            return "alias:" .. a.name:lower()
        end
    elseif type(a) == "string" and a ~= "" then
        return "alias:" .. a:lower()
    end

    local h = hosts and hosts[m]
    if h and #h >= 3 then
        local hl = h:lower()
        if not GENERIC_HOSTS[hl] then
            return "host:" .. hl
        end
    end
    return "mac:" .. m
end

-- Return all MACs that belong to the same merged device group as target_mac
function M.get_group_macs(target_mac, all_macs_set, hosts, aliases)
    local m = target_mac:lower()
    local key = M.resolve_device_key(m, hosts, aliases)
    local res = {}
    local seen = {}
    local function add(x)
        x = x:lower()
        if M.is_valid_mac(x) and not seen[x] then
            seen[x] = true
            table.insert(res, x)
        end
    end
    add(m)
    if all_macs_set then
        for x in pairs(all_macs_set) do
            if M.resolve_device_key(x, hosts, aliases) == key then
                add(x)
            end
        end
    end
    if aliases then
        for x in pairs(aliases) do
            if M.resolve_device_key(x, hosts, aliases) == key then
                add(x)
            end
        end
    end
    if hosts then
        for x in pairs(hosts) do
            if M.resolve_device_key(x, hosts, aliases) == key then
                add(x)
            end
        end
    end
    table.sort(res)
    return res, key
end

-- Append an alert entry into /tmp/netglass/alerts.json (ring buffer of last 50 alerts)
function M.append_alert(entry)
    local alerts = M.read_json(M.ALERTS_FILE)
    if type(alerts) ~= "table" then alerts = {} end
    entry.ts = entry.ts or os.time()
    entry.id = entry.id or ("a_" .. tostring(entry.ts) .. "_" .. tostring(#alerts + 1))
    entry.read = false
    table.insert(alerts, 1, entry)
    while #alerts > 50 do
        table.remove(alerts)
    end
    fs.mkdirr(M.TMP_DIR)
    M.write_json(M.ALERTS_FILE, alerts)
    return entry
end

return M
