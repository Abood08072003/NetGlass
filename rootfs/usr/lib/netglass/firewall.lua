#!/usr/bin/lua
-- NetGlass Unified Control Engine for OpenWrt (fw4/nftables + legacy fw3/iptables):
-- 1) Per-Device & Per-Network Internet Block (native nftables inet table, or iptables/ip6tables)
-- 2) Per-Device & Per-Network App & Website Blocker (QUIC + DNS wire + TLS SNI/HTTP Host)
-- 3) Per-Device & Per-Network Speed Limiter (tc HTB + fq_codel + nftables/iptables CONNMARK)
-- 4) Per-Device & Per-Network Data Quota (Daily/Weekly/Monthly -> auto Block or Throttle)
-- 5) Per-Device & Per-Network Time Schedule (Bedtime / Scheduled Block)

package.path = "/usr/lib/netglass/?.lua;" .. package.path

local fs = require "nixio.fs"
local C = require "common"

local M = {}

-- Curated catalog of popular apps & services with their core domains
M.APP_CATALOG = {
    { id = "youtube",   ar = "يوتيوب",       en = "YouTube",     domains = { "youtube.com", "youtu.be", "googlevideo.com", "ytimg.com", "youtubei.googleapis.com" } },
    { id = "facebook",  ar = "فيسبوك",       en = "Facebook",    domains = { "facebook.com", "fbcdn.net", "fbsbx.com", "fb.com", "messenger.com" } },
    { id = "instagram", ar = "إنستغرام",     en = "Instagram",   domains = { "instagram.com", "cdninstagram.com", "ig.me" } },
    { id = "tiktok",    ar = "تيك توك",      en = "TikTok",      domains = { "tiktok.com", "tiktokcdn.com", "tiktokv.com", "byteoversea.com", "musical.ly", "ibytedtos.com" } },
    { id = "whatsapp",  ar = "واتساب",       en = "WhatsApp",    domains = { "whatsapp.net", "whatsapp.com", "wa.me" } },
    { id = "snapchat",  ar = "سناب شات",     en = "Snapchat",    domains = { "snapchat.com", "sc-cdn.net", "snap-dev.net", "snapkit.com" } },
    { id = "telegram",  ar = "تيليجرام",     en = "Telegram",    domains = { "telegram.org", "t.me", "telegra.ph", "telesco.pe" } },
    { id = "twitter",   ar = "إكس / تويتر",   en = "X / Twitter", domains = { "x.com", "twitter.com", "twimg.com", "t.co" } },
    { id = "netflix",   ar = "نتفليكس",      en = "Netflix",     domains = { "netflix.com", "nflxvideo.net", "nflximg.net", "nflxso.net" } },
    { id = "pubg",      ar = "ببجي",         en = "PUBG",        domains = { "pubgmobile.com", "igamecj.com", "proximabeta.com", "tencentgames.com", "gcloudsdk.com" } },
    { id = "roblox",    ar = "روبلوكس",      en = "Roblox",      domains = { "roblox.com", "rbxcdn.com" } },
    { id = "playstore", ar = "متجر بلاي",    en = "Play Store",  domains = { "play.google.com", "gvt1.com", "android.clients.google.com" } },
    { id = "chatgpt",   ar = "شات جي بي تي", en = "ChatGPT",     domains = { "chatgpt.com", "openai.com", "oaistatic.com" } },
}

local APP_BY_ID = {}
for _, app in ipairs(M.APP_CATALOG) do
    APP_BY_ID[app.id] = app
end

-- Strict domain sanitizer (prevents any shell metacharacters)
function M.sanitize_domain(raw)
    if type(raw) ~= "string" then return nil end
    local d = raw:lower():gsub("^%s+", ""):gsub("%s+$", "")
    d = d:gsub("^https?://", "")
    d = d:gsub("/.*$", "")
    d = d:gsub(":.*$", "")
    d = d:gsub("^www%.", "")
    if #d < 3 or #d > 120 then return nil end
    if not d:find(".", 1, true) then return nil end
    if not d:match("^[a-z0-9][a-z0-9%-%.]+[a-z0-9]$") then return nil end
    if d:find("%.%.") then return nil end
    return d
end

-- Encode domain into DNS wire-format hex string for xt_string --hex-string
function M.domain_to_dns_hex(domain)
    local parts = {}
    for lbl in domain:gmatch("[^%.]+") do
        if #lbl == 0 or #lbl > 63 then return nil end
        table.insert(parts, string.format("|%02x|%s", #lbl, lbl))
    end
    if #parts == 0 then return nil end
    return table.concat(parts, "") .. "|"
end

-- Validate HH:MM time string
function M.sanitize_hhmm(s)
    if type(s) ~= "string" then return nil end
    local h, m = s:match("^(%d%d?):(%d%d)$")
    if not h then return nil end
    h, m = tonumber(h), tonumber(m)
    if h < 0 or h > 23 or m < 0 or m > 59 then return nil end
    return string.format("%02d:%02d", h, m)
end

-- Check if current HH:MM falls inside [start_hhmm, end_hhmm) (supports overnight windows like 23:00 -> 06:00)
function M.is_in_schedule(start_hhmm, end_hhmm, now_hhmm)
    local sh, sm = (start_hhmm or ""):match("^(%d%d):(%d%d)$")
    local eh, em = (end_hhmm or ""):match("^(%d%d):(%d%d)$")
    local nh, nm = (now_hhmm or os.date("%H:%M")):match("^(%d%d):(%d%d)$")
    if not sh or not eh or not nh then return false end
    local s = tonumber(sh) * 60 + tonumber(sm)
    local e = tonumber(eh) * 60 + tonumber(em)
    local n = tonumber(nh) * 60 + tonumber(nm)
    if s == e then return false end
    if s < e then
        return n >= s and n < e
    else
        -- Overnight wrap (e.g., 23:00 to 06:00)
        return n >= s or n < e
    end
end

-- Load persistent rules.json
function M.load_rules()
    local data = C.read_json(C.RULES_FILE)
    if type(data) ~= "table" then
        data = {}
    end
    if type(data.blocks) ~= "table" then
        data.blocks = {}
    end
    return data
end

-- Normalized random_mac_guard settings stored inside rules.json
function M.get_random_mac_guard(rules_doc)
    local doc = rules_doc or M.load_rules()
    local g = type(doc.random_mac_guard) == "table" and doc.random_mac_guard or {}
    local net = type(g.network) == "string" and g.network:gsub("[^a-zA-Z0-9_%-]", "") or "all"
    if net == "" then net = "all" end
    return {
        enabled = g.enabled == true,
        network = net,
        updated_at = tonumber(g.updated_at) or 0,
    }
end

-- Kick all currently connected randomized-MAC Wi-Fi clients on target network ("all" or specific LAN name)
function M.kick_random_macs(target_net, ban_ms)
    ban_ms = math.max(5000, math.min(60000, math.floor(tonumber(ban_ms) or 15000)))
    local topo = C.discover_topology()
    local online_wifi = C.get_online_wifi(topo)
    local ok_ubus, ubus_mod = pcall(require, "ubus")
    if not ok_ubus then return 0, {} end
    local conn = ubus_mod.connect()
    if not conn then return 0, {} end
    local kicked = 0
    local kicked_list = {}
    for mac, w in pairs(online_wifi) do
        if C.is_random_mac(mac) and w.ifname then
            if not target_net or target_net == "" or target_net == "all" or w.network == target_net then
                conn:call("hostapd." .. w.ifname, "del_client", {
                    addr = mac,
                    reason = 5,
                    deauth = true,
                    ban_time = ban_ms,
                })
                kicked = kicked + 1
                table.insert(kicked_list, mac)
            end
        end
    end
    conn:close()
    return kicked, kicked_list
end

-- Save persistent rules.json
function M.save_rules(data)
    fs.mkdirr(C.ETC_DIR)
    return C.write_json(C.RULES_FILE, data)
end

-- Compute used bytes for a set of MACs on a target network over period ("day" | "week" | "month")
function M.compute_quota_usage(macs, network, qperiod)
    local mac_set = {}
    for _, m in ipairs(macs or {}) do mac_set[m:lower()] = true end
    local net_filter = (network and network ~= "" and network ~= "all") and network or nil
    local data_dir = C.get_data_dir()
    local now = os.time()
    local today = os.date("%Y-%m-%d", now)

    local days = {}
    if qperiod == "week" then
        for i = 0, 6 do
            table.insert(days, os.date("%Y-%m-%d", now - (i * 86400)))
        end
    elseif qperiod == "month" then
        local ym = os.date("%Y-%m", now)
        local dom = tonumber(os.date("%d", now)) or 1
        for d = 1, dom do
            table.insert(days, string.format("%s-%02d", ym, d))
        end
    else
        table.insert(days, today)
    end

    local total = 0
    for _, dstr in ipairs(days) do
        local hpath = C.TMP_DIR .. "/hourly/" .. dstr .. ".tsv"
        if not fs.stat(hpath) then hpath = data_dir .. "/hourly/" .. dstr .. ".tsv" end
        if fs.stat(hpath) then
            for _, cols in ipairs(C.read_tsv(hpath)) do
                if #cols >= 7 and mac_set[cols[2]:lower()] then
                    if not net_filter or cols[4] == net_filter then
                        total = total + (tonumber(cols[6]) or 0) + (tonumber(cols[7]) or 0)
                    end
                end
            end
        end
    end
    return total
end

-- Evaluate all dynamic rules (quota & schedule) and return status map + whether enforcement state changed
function M.evaluate_dynamic_rules(emit_alerts)
    local rules_doc = M.load_rules()
    local prev_dyn = C.read_json(C.DYNAMIC_STATE_FILE) or {}
    local dyn = {}
    local changed = false
    local now_hhmm = os.date("%H:%M")

    for _, r in ipairs(rules_doc.blocks or {}) do
        if r.type == "quota" then
            local limit_mb = tonumber(r.limit_mb) or 0
            local limit_bytes = limit_mb * 1048576
            local used = M.compute_quota_usage(r.macs, r.network, r.quota_period or "day")
            local exceeded = (r.enabled ~= false) and (limit_bytes > 0) and (used >= limit_bytes)
            local pct = limit_bytes > 0 and math.min(999, math.floor((used / limit_bytes) * 1000 + 0.5) / 10) or 0
            dyn[r.id] = {
                type = "quota",
                used_bytes = math.floor(used),
                limit_bytes = math.floor(limit_bytes),
                pct = pct,
                exceeded = exceeded,
                enforced = exceeded,
            }
            local was = prev_dyn[r.id] and prev_dyn[r.id].enforced or false
            if was ~= exceeded then
                changed = true
                if emit_alerts and exceeded then
                    C.append_alert({
                        type = "quota_exceeded",
                        mac = r.macs and r.macs[1] or "",
                        name = r.label or "",
                        network = r.network or "all",
                        limit_mb = limit_mb,
                        action_taken = r.on_exceed or "block",
                    })
                end
            end
        elseif r.type == "schedule" then
            local in_win = (r.enabled ~= false) and M.is_in_schedule(r.start_time, r.end_time, now_hhmm)
            dyn[r.id] = {
                type = "schedule",
                active_now = in_win,
                enforced = in_win,
            }
            local was = prev_dyn[r.id] and prev_dyn[r.id].enforced or false
            if was ~= in_win then
                changed = true
                if emit_alerts and in_win then
                    C.append_alert({
                        type = "schedule_active",
                        mac = r.macs and r.macs[1] or "",
                        name = r.label or "",
                        network = r.network or "all",
                        window = (r.start_time or "") .. "-" .. (r.end_time or ""),
                    })
                end
            end
        end
    end

    fs.mkdirr(C.TMP_DIR)
    C.write_json(C.DYNAMIC_STATE_FILE, dyn)
    return dyn, changed
end

-- Collect unique sanitized domains for an apps/domains rule
local function collect_rule_domains(rule)
    local out = {}
    local seen = {}
    local function add(d)
        local sd = M.sanitize_domain(d)
        if sd and not seen[sd] then
            seen[sd] = true
            table.insert(out, sd)
        end
    end
    if type(rule.apps) == "table" then
        for _, aid in ipairs(rule.apps) do
            local app = APP_BY_ID[aid]
            if app then
                for _, d in ipairs(app.domains) do add(d) end
            end
        end
    end
    if type(rule.domains) == "table" then
        for _, d in ipairs(rule.domains) do add(d) end
    end
    return out
end

-- Check if iptables xt_string is available (works on both legacy iptables and iptables-nft + iptables-mod-filter)
function M.has_string_match()
    return os.execute("iptables -m string --help >/dev/null 2>&1") == 0
end

-- Check if native nftables (OpenWrt 22.03+ / fw4) is available
function M.has_nft()
    return os.execute("command -v nft >/dev/null 2>&1") == 0
end

-- Build and execute firewall (native nftables on fw4, or iptables/ip6tables on fw3) + tc HTB shaping atomically
function M.apply(dyn_state)
    local rules_doc = M.load_rules()
    local topo = C.discover_topology()
    local use_nft = M.has_nft()
    local has_string = M.has_string_match()
    local dyn = dyn_state or M.evaluate_dynamic_rules(false)

    local cmds = {}
    local function add_cmd(s) table.insert(cmds, s) end

    -- Native nftables rule buckets (used when use_nft == true)
    local nft_fwd = {}
    local nft_qos_pre = {}
    local nft_qos_post = {}

    -- 1. Reset filter & mangle isolated chains
    if use_nft then
        if has_string then
            -- Keep only filter chains for xt_string app/domain matching (iptables-nft)
            for _, ipt in ipairs({ "iptables", "ip6tables" }) do
                add_cmd(ipt .. " -N NETGLASS_FWD 2>/dev/null || true")
                add_cmd(ipt .. " -F NETGLASS_FWD")
                add_cmd(ipt .. " -C FORWARD -j NETGLASS_FWD 2>/dev/null || " .. ipt .. " -I FORWARD 1 -j NETGLASS_FWD")

                add_cmd(ipt .. " -N NETGLASS_IN 2>/dev/null || true")
                add_cmd(ipt .. " -F NETGLASS_IN")
                add_cmd(ipt .. " -C INPUT -j NETGLASS_IN 2>/dev/null || " .. ipt .. " -I INPUT 1 -j NETGLASS_IN")
            end
        end
    else
        for _, ipt in ipairs({ "iptables", "ip6tables" }) do
            add_cmd(ipt .. " -N NETGLASS_FWD 2>/dev/null || true")
            add_cmd(ipt .. " -F NETGLASS_FWD")
            add_cmd(ipt .. " -C FORWARD -j NETGLASS_FWD 2>/dev/null || " .. ipt .. " -I FORWARD 1 -j NETGLASS_FWD")

            add_cmd(ipt .. " -N NETGLASS_IN 2>/dev/null || true")
            add_cmd(ipt .. " -F NETGLASS_IN")
            add_cmd(ipt .. " -C INPUT -j NETGLASS_IN 2>/dev/null || " .. ipt .. " -I INPUT 1 -j NETGLASS_IN")

            add_cmd(ipt .. " -t mangle -N NETGLASS_QOS_PRE 2>/dev/null || true")
            add_cmd(ipt .. " -t mangle -F NETGLASS_QOS_PRE")
            add_cmd(ipt .. " -t mangle -C PREROUTING -j NETGLASS_QOS_PRE 2>/dev/null || " .. ipt .. " -t mangle -I PREROUTING 1 -j NETGLASS_QOS_PRE")

            add_cmd(ipt .. " -t mangle -N NETGLASS_QOS_POST 2>/dev/null || true")
            add_cmd(ipt .. " -t mangle -F NETGLASS_QOS_POST")
            add_cmd(ipt .. " -t mangle -C POSTROUTING -j NETGLASS_QOS_POST 2>/dev/null || " .. ipt .. " -t mangle -I POSTROUTING 1 -j NETGLASS_QOS_POST")
        end
    end

    -- Collect all LAN bridge devices & active WAN devices for tc HTB management
    local all_lan_devs = {}
    for _, ninfo in pairs(topo.lan_nets) do
        if ninfo.device and ninfo.device:match("^[a-zA-Z0-9_%-%.]+$") then
            table.insert(all_lan_devs, ninfo.device)
        end
    end
    table.sort(all_lan_devs)

    local all_wan_devs = {}
    for _, winfo in pairs(topo.wan_nets) do
        if winfo.device and winfo.device:match("^[a-zA-Z0-9_%-%.]+$") then
            table.insert(all_wan_devs, winfo.device)
        end
    end
    table.sort(all_wan_devs)

    -- Always clear previous NetGlass HTB qdiscs cleanly first
    for _, dev in ipairs(all_lan_devs) do
        add_cmd("tc qdisc del dev " .. dev .. " root 2>/dev/null || true")
    end
    for _, dev in ipairs(all_wan_devs) do
        add_cmd("tc qdisc del dev " .. dev .. " root 2>/dev/null || true")
    end

    local applied_rules = 0
    local speed_entries = {} -- { mark, hex, macs, in_if_flag, in_dev, target_lan_devs, dl_kbps, ul_kbps }

    local function resolve_net(net)
        if not net or net == "" or net == "all" then
            return "", nil, all_lan_devs
        end
        local ninfo = topo.lan_nets[net]
        if ninfo and ninfo.device and ninfo.device:match("^[a-zA-Z0-9_%-%.]+$") then
            return " -i " .. ninfo.device, ninfo.device, { ninfo.device }
        end
        return nil, nil, {}
    end

    local function get_valid_macs(macs)
        local out = {}
        for _, mac in ipairs(macs or {}) do
            if C.is_valid_mac(mac) then table.insert(out, mac:lower()) end
        end
        return out
    end

    local function emit_full_block(valid_macs, in_if_flag, in_dev)
        if use_nft then
            local if_expr = in_dev and ('iifname "' .. in_dev .. '" ') or ""
            for _, mac in ipairs(valid_macs) do
                table.insert(nft_fwd, "        " .. if_expr .. "ether saddr " .. mac .. " reject with icmpx type admin-prohibited")
            end
        else
            for _, mac in ipairs(valid_macs) do
                local umac = mac:upper()
                add_cmd("iptables -A NETGLASS_FWD" .. in_if_flag .. " -m mac --mac-source " .. umac .. " -j REJECT --reject-with icmp-net-prohibited")
                add_cmd("ip6tables -A NETGLASS_FWD" .. in_if_flag .. " -m mac --mac-source " .. umac .. " -j REJECT")
            end
        end
    end

    local mark_seq = 0
    local function queue_speed_limit(valid_macs, in_if_flag, in_dev, target_lan_devs, dl_kbps, ul_kbps)
        dl_kbps = math.floor(tonumber(dl_kbps) or 0)
        ul_kbps = math.floor(tonumber(ul_kbps) or 0)
        if dl_kbps <= 0 and ul_kbps <= 0 then return false end
        if dl_kbps > 0 and dl_kbps < 32 then dl_kbps = 32 end
        if ul_kbps > 0 and ul_kbps < 32 then ul_kbps = 32 end
        mark_seq = mark_seq + 1
        local mark = 256 + mark_seq -- 0x101, 0x102...
        table.insert(speed_entries, {
            mark = mark,
            hex = string.format("%x", mark),
            macs = valid_macs,
            in_if_flag = in_if_flag,
            in_dev = in_dev,
            target_lan_devs = target_lan_devs,
            dl_kbps = dl_kbps,
            ul_kbps = ul_kbps,
        })
        return true
    end

    for _, rule in ipairs(rules_doc.blocks or {}) do
        if rule.enabled ~= false then
            local in_if_flag, in_dev, target_lan_devs = resolve_net(rule.network)
            local valid_macs = get_valid_macs(rule.macs)
            if in_if_flag ~= nil and #valid_macs > 0 then
                if rule.type == "internet" then
                    emit_full_block(valid_macs, in_if_flag, in_dev)
                    applied_rules = applied_rules + 1

                elseif rule.type == "apps" and has_string then
                    local domains = collect_rule_domains(rule)
                    if #domains > 0 then
                        local if_expr = in_dev and ('iifname "' .. in_dev .. '" ') or ""
                        for _, mac in ipairs(valid_macs) do
                            local umac = mac:upper()
                            local base = in_if_flag .. " -m mac --mac-source " .. umac
                            if use_nft then
                                table.insert(nft_fwd, "        " .. if_expr .. "ether saddr " .. mac .. " udp dport 443 reject with icmpx type port-unreachable")
                            else
                                add_cmd("iptables -A NETGLASS_FWD" .. base .. " -p udp --dport 443 -j REJECT --reject-with icmp-port-unreachable")
                                add_cmd("ip6tables -A NETGLASS_FWD" .. base .. " -p udp --dport 443 -j REJECT")
                            end
                            for _, dom in ipairs(domains) do
                                local dns_hex = M.domain_to_dns_hex(dom)
                                if dns_hex then
                                    add_cmd("iptables -A NETGLASS_IN" .. base .. " -p udp --dport 53 -m string --algo bm --icase --hex-string '" .. dns_hex .. "' -j DROP")
                                    add_cmd("iptables -A NETGLASS_FWD" .. base .. " -p udp --dport 53 -m string --algo bm --icase --hex-string '" .. dns_hex .. "' -j DROP")
                                    add_cmd("ip6tables -A NETGLASS_IN" .. base .. " -p udp --dport 53 -m string --algo bm --icase --hex-string '" .. dns_hex .. "' -j DROP")
                                    add_cmd("ip6tables -A NETGLASS_FWD" .. base .. " -p udp --dport 53 -m string --algo bm --icase --hex-string '" .. dns_hex .. "' -j DROP")
                                end
                                add_cmd("iptables -A NETGLASS_FWD" .. base .. " -p tcp --dport 443 -m string --algo bm --icase --string '" .. dom .. "' -j REJECT --reject-with tcp-reset")
                                add_cmd("iptables -A NETGLASS_FWD" .. base .. " -p tcp --dport 80 -m string --algo bm --icase --string '" .. dom .. "' -j REJECT --reject-with tcp-reset")
                                add_cmd("ip6tables -A NETGLASS_FWD" .. base .. " -p tcp --dport 443 -m string --algo bm --icase --string '" .. dom .. "' -j REJECT --reject-with tcp-reset")
                                add_cmd("ip6tables -A NETGLASS_FWD" .. base .. " -p tcp --dport 80 -m string --algo bm --icase --string '" .. dom .. "' -j REJECT --reject-with tcp-reset")
                            end
                        end
                        applied_rules = applied_rules + 1
                    end

                elseif rule.type == "speed" then
                    if queue_speed_limit(valid_macs, in_if_flag, in_dev, target_lan_devs, rule.dl_kbps, rule.ul_kbps) then
                        applied_rules = applied_rules + 1
                    end

                elseif rule.type == "quota" then
                    local st = dyn[rule.id]
                    if st and st.enforced then
                        if rule.on_exceed == "throttle" then
                            local tk = tonumber(rule.throttle_kbps) or 512
                            if queue_speed_limit(valid_macs, in_if_flag, in_dev, target_lan_devs, tk, tk) then
                                applied_rules = applied_rules + 1
                            end
                        else
                            emit_full_block(valid_macs, in_if_flag, in_dev)
                            applied_rules = applied_rules + 1
                        end
                    end

                elseif rule.type == "schedule" then
                    local st = dyn[rule.id]
                    if st and st.enforced then
                        emit_full_block(valid_macs, in_if_flag, in_dev)
                        applied_rules = applied_rules + 1
                    end
                end
            end
        end
    end

    -- 2. Apply tc HTB + fq_codel + CONNMARK shaping if any speed limits are active
    if #speed_entries > 0 then
        local need_lan_htb = {}
        local need_wan_htb = false

        for _, se in ipairs(speed_entries) do
            if use_nft then
                local if_expr = se.in_dev and ('iifname "' .. se.in_dev .. '" ') or ""
                for _, mac in ipairs(se.macs) do
                    table.insert(nft_qos_pre, "        " .. if_expr .. "ether saddr " .. mac .. " ct mark set " .. tostring(se.mark))
                end
            else
                for _, mac in ipairs(se.macs) do
                    local umac = mac:upper()
                    for _, ipt in ipairs({ "iptables", "ip6tables" }) do
                        add_cmd(ipt .. " -t mangle -A NETGLASS_QOS_PRE" .. se.in_if_flag .. " -m mac --mac-source " .. umac .. " -j CONNMARK --set-mark " .. tostring(se.mark))
                    end
                end
            end
            if se.dl_kbps > 0 then
                for _, ldev in ipairs(se.target_lan_devs) do need_lan_htb[ldev] = true end
            end
            if se.ul_kbps > 0 then
                need_wan_htb = true
            end
        end

        if use_nft then
            table.insert(nft_qos_pre, "        ct mark != 0 meta mark set ct mark")
            table.insert(nft_qos_post, "        ct mark != 0 meta mark set ct mark")
        else
            for _, ipt in ipairs({ "iptables", "ip6tables" }) do
                add_cmd(ipt .. " -t mangle -A NETGLASS_QOS_PRE -j CONNMARK --restore-mark")
                add_cmd(ipt .. " -t mangle -A NETGLASS_QOS_POST -j CONNMARK --restore-mark")
            end
        end

        -- Setup root HTB + unthrottled default class 1:999 on required LAN bridges (Download)
        for ldev in pairs(need_lan_htb) do
            add_cmd("tc qdisc add dev " .. ldev .. " root handle 1: htb default 999")
            add_cmd("tc class add dev " .. ldev .. " parent 1: classid 1:999 htb rate 1000mbit ceil 1000mbit")
            add_cmd("tc qdisc add dev " .. ldev .. " parent 1:999 fq_codel")
        end

        -- Setup root HTB + unthrottled default class 1:999 on WAN devices (Upload)
        if need_wan_htb then
            for _, wdev in ipairs(all_wan_devs) do
                add_cmd("tc qdisc add dev " .. wdev .. " root handle 1: htb default 999 2>/dev/null || true")
                add_cmd("tc class add dev " .. wdev .. " parent 1: classid 1:999 htb rate 1000mbit ceil 1000mbit 2>/dev/null || true")
                add_cmd("tc qdisc add dev " .. wdev .. " parent 1:999 fq_codel 2>/dev/null || true")
            end
        end

        -- Attach per-device HTB classes & fwmark filters
        for _, se in ipairs(speed_entries) do
            if se.dl_kbps > 0 then
                for _, ldev in ipairs(se.target_lan_devs) do
                    add_cmd("tc class add dev " .. ldev .. " parent 1: classid 1:" .. se.hex .. " htb rate " .. tostring(se.dl_kbps) .. "kbit ceil " .. tostring(se.dl_kbps) .. "kbit")
                    add_cmd("tc qdisc add dev " .. ldev .. " parent 1:" .. se.hex .. " fq_codel")
                    add_cmd("tc filter add dev " .. ldev .. " parent 1: protocol ip prio 1 handle " .. tostring(se.mark) .. " fw flowid 1:" .. se.hex)
                    add_cmd("tc filter add dev " .. ldev .. " parent 1: protocol ipv6 prio 2 handle " .. tostring(se.mark) .. " fw flowid 1:" .. se.hex)
                end
            end
            if se.ul_kbps > 0 then
                for _, wdev in ipairs(all_wan_devs) do
                    add_cmd("tc class add dev " .. wdev .. " parent 1: classid 1:" .. se.hex .. " htb rate " .. tostring(se.ul_kbps) .. "kbit ceil " .. tostring(se.ul_kbps) .. "kbit 2>/dev/null || true")
                    add_cmd("tc qdisc add dev " .. wdev .. " parent 1:" .. se.hex .. " fq_codel 2>/dev/null || true")
                    add_cmd("tc filter add dev " .. wdev .. " parent 1: protocol ip prio 1 handle " .. tostring(se.mark) .. " fw flowid 1:" .. se.hex .. " 2>/dev/null || true")
                    add_cmd("tc filter add dev " .. wdev .. " parent 1: protocol ipv6 prio 2 handle " .. tostring(se.mark) .. " fw flowid 1:" .. se.hex .. " 2>/dev/null || true")
                end
            end
        end
    end

    fs.mkdirr(C.TMP_DIR)

    -- 3. Load native nftables table atomically when nft is available
    if use_nft then
        local nft_path = C.TMP_DIR .. "/netglass.nft"
        local nft_lines = {
            "table inet netglass",
            "delete table inet netglass",
        }
        if #nft_fwd > 0 or #nft_qos_pre > 0 or #nft_qos_post > 0 then
            table.insert(nft_lines, "table inet netglass {")
            if #nft_fwd > 0 then
                table.insert(nft_lines, "    chain forward {")
                table.insert(nft_lines, "        type filter hook forward priority filter - 5; policy accept;")
                for _, l in ipairs(nft_fwd) do table.insert(nft_lines, l) end
                table.insert(nft_lines, "    }")
            end
            if #nft_qos_pre > 0 then
                table.insert(nft_lines, "    chain qos_pre {")
                table.insert(nft_lines, "        type filter hook prerouting priority mangle; policy accept;")
                for _, l in ipairs(nft_qos_pre) do table.insert(nft_lines, l) end
                table.insert(nft_lines, "    }")
            end
            if #nft_qos_post > 0 then
                table.insert(nft_lines, "    chain qos_post {")
                table.insert(nft_lines, "        type filter hook postrouting priority mangle; policy accept;")
                for _, l in ipairs(nft_qos_post) do table.insert(nft_lines, l) end
                table.insert(nft_lines, "    }")
            end
            table.insert(nft_lines, "}")
        end
        C.write_file_atomic(nft_path, table.concat(nft_lines, "\n") .. "\n")
        table.insert(cmds, 1, "nft -f " .. nft_path)
    end

    local script_path = C.TMP_DIR .. "/apply_fw.sh"
    C.write_file_atomic(script_path, "#!/bin/sh\n" .. table.concat(cmds, "\n") .. "\n")
    local rc = os.execute("sh " .. script_path .. " >/dev/null 2>&1")
    return rc == 0, applied_rules, has_string
end

-- Build a quick map mac_lower -> list of active rules affecting it (including live quota/schedule status)
function M.get_mac_block_map()
    local rules_doc = M.load_rules()
    local dyn = C.read_json(C.DYNAMIC_STATE_FILE) or {}
    local map = {}
    for _, rule in ipairs(rules_doc.blocks or {}) do
        if rule.enabled ~= false and type(rule.macs) == "table" then
            local dst = dyn[rule.id]
            for _, mac in ipairs(rule.macs) do
                local m = mac:lower()
                if not map[m] then map[m] = {} end
                table.insert(map[m], {
                    id = rule.id,
                    network = rule.network or "all",
                    type = rule.type or "internet",
                    apps = rule.apps or {},
                    domains = rule.domains or {},
                    dl_kbps = rule.dl_kbps,
                    ul_kbps = rule.ul_kbps,
                    limit_mb = rule.limit_mb,
                    quota_period = rule.quota_period,
                    on_exceed = rule.on_exceed,
                    start_time = rule.start_time,
                    end_time = rule.end_time,
                    used_bytes = dst and dst.used_bytes or 0,
                    limit_bytes = dst and dst.limit_bytes or ((tonumber(rule.limit_mb) or 0) * 1048576),
                    pct = dst and dst.pct or 0,
                    enforced = dst and dst.enforced or false,
                })
            end
        end
    end
    return map
end

-- CLI mode: `lua /usr/lib/netglass/firewall.lua apply`
if arg and arg[1] == "apply" then
    local dyn = M.evaluate_dynamic_rules(false)
    local ok, cnt, hs = M.apply(dyn)
    print(string.format("NetGlass firewall applied: ok=%s backend=%s rules=%d xt_string=%s", tostring(ok), M.has_nft() and "nftables" or "iptables", cnt, tostring(hs)))
    os.exit(ok and 0 or 1)
end

return M
