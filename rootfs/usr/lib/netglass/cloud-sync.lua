#!/usr/bin/lua
-- NetGlass On-Demand Cloud Sync Helper (Netlify Blobs & Cloudflare Workers compatible)
-- Sends only a tiny ~100B GET /api/wake probe when idle (zero 20KB snapshot uploads!).
-- Automatically wakes up and pushes snapshots (~12s cadence) ONLY while an external client is viewing NetGlass.

package.path = "/usr/lib/netglass/?.lua;" .. package.path

local fs = require "nixio.fs"
local jsonc = require "luci.jsonc"
local C = require "common"

local CFG_FILE = "/etc/netglass/cloud.json"
local cfg = C.read_json(CFG_FILE)
if type(cfg) ~= "table" or cfg.enabled ~= true then
    os.exit(0)
end

local worker_url = (cfg.worker_url or ""):gsub("/+$", "")
local token = (cfg.token or ""):gsub("^%s+", ""):gsub("%s+$", "")
if not worker_url:match("^https://[a-zA-Z0-9%.%-_/:]+$") or #token < 8 then
    os.exit(0)
end

-- Simple stale-safe lockfile in RAM so overlapping cron ticks never pile up
local LOCK_FILE = "/tmp/netglass/cloud_sync.lock"
fs.mkdirr("/tmp/netglass")
local st = fs.stat(LOCK_FILE)
if st and (os.time() - (st.mtime or 0)) < 55 then
    os.exit(0)
end
C.write_file_atomic(LOCK_FILE, tostring(os.time()))

local function cleanup()
    pcall(fs.unlink, LOCK_FILE)
end

local safe_tok = token:gsub("'", "")
local has_curl = (os.execute("command -v curl >/dev/null 2>&1") == 0)

local function http_get(url, out_file)
    local cmd
    if has_curl then
        cmd = string.format(
            "curl -fsS --max-time 8 -H 'X-NetGlass-Token: %s' '%s' -o '%s' 2>/dev/null",
            safe_tok, url, out_file
        )
    else
        cmd = string.format(
            "uclient-fetch -q -T 8 --header='X-NetGlass-Token: %s' -O '%s' '%s' 2>/dev/null",
            safe_tok, out_file, url
        )
    end
    return os.execute(cmd) == 0
end

local function http_post(url, body_file, out_file)
    local cmd
    if has_curl then
        cmd = string.format(
            "curl -fsS --max-time 12 -X POST '%s' -H 'Content-Type: application/json' -H 'X-NetGlass-Token: %s' --data-binary '@%s' -o '%s' 2>/dev/null",
            url, safe_tok, body_file, out_file
        )
    else
        cmd = string.format(
            "uclient-fetch -q -T 12 --header='Content-Type: application/json' --header='X-NetGlass-Token: %s' --post-file='%s' -O '%s' '%s' 2>/dev/null",
            safe_tok, body_file, out_file, url
        )
    end
    return os.execute(cmd) == 0
end

local function fetch_local(qs)
    local p = io.popen("uclient-fetch -q -T 8 -O - 'http://127.0.0.1/cgi-bin/netglass?" .. qs .. "' 2>/dev/null")
    if not p then return nil end
    local raw = p:read("*a")
    p:close()
    if not raw or raw == "" then return nil end
    return jsonc.parse(raw)
end

local function apply_commands(commands)
    if type(commands) ~= "table" or #commands == 0 then return end
    local local_tok = (C.read_file("/etc/netglass/auth.token") or ""):gsub("^%s+", ""):gsub("%s+$", "")
    local safe_ltok = local_tok:gsub("'", "")
    for _, c in ipairs(commands) do
        if type(c) == "table" and type(c.action) == "string" and c.action:match("^[a-z_]+$") then
            local parts = { "action=" .. c.action }
            if type(c.params) == "table" then
                for k, v in pairs(c.params) do
                    if tostring(k):match("^[a-zA-Z0-9_%-]+$") then
                        local enc = tostring(v):gsub("([^%w%-_%.~])", function(ch)
                            return string.format("%%%02X", string.byte(ch))
                        end)
                        table.insert(parts, tostring(k) .. "=" .. enc)
                    end
                end
            end
            local url = "http://127.0.0.1/cgi-bin/netglass?" .. table.concat(parts, "&")
            if has_curl then
                local hdr = safe_ltok ~= "" and ("-H 'X-NetGlass-Token: " .. safe_ltok .. "' ") or ""
                os.execute("curl -fsS --max-time 10 " .. hdr .. "'" .. url .. "' >/dev/null 2>&1")
            else
                local hdr = safe_ltok ~= "" and ("--header='X-NetGlass-Token: " .. safe_ltok .. "' ") or ""
                os.execute("uclient-fetch -q -T 10 " .. hdr .. "-O /dev/null '" .. url .. "' 2>/dev/null")
            end
        end
    end
end

local body_file = "/tmp/netglass/cloud_sync_body.json"
local resp_file = "/tmp/netglass/cloud_sync_resp.json"
local wake_file = "/tmp/netglass/cloud_wake.json"

local function do_sync()
    local payload = {
        summary = fetch_local("action=summary&period=day&net=all"),
        live = fetch_local("action=live"),
        rules = fetch_local("action=rules"),
        ping = fetch_local("action=ping"),
        alerts = fetch_local("action=alerts"),
    }
    if not payload.live and not payload.summary then
        return nil
    end
    C.write_json(body_file, payload)
    if not http_post(worker_url .. "/api/sync", body_file, resp_file) then
        return nil
    end
    local resp = C.read_json(resp_file)
    if type(resp) == "table" then
        apply_commands(resp.commands)
    end
    return resp
end

-- Step 1: Tiny On-Demand wake probe (does NOT upload 20 KB when idle!)
if not http_get(worker_url .. "/api/wake", wake_file) then
    cleanup()
    os.exit(1)
end

local wake = C.read_json(wake_file)
if type(wake) ~= "table" then
    cleanup()
    os.exit(0)
end

if wake.active ~= true and wake.has_commands ~= true and wake.need_initial ~= true then
    cleanup()
    os.exit(0)
end

-- Step 2: Awake (or initial seed / pending commands) -> push snapshot immediately
local start_ts = os.time()
local resp = do_sync()

-- Step 3: While remote client remains active, push fast ~12s live updates within this cron minute
local loops = 0
while type(resp) == "table" and resp.active == true and loops < 4 and (os.time() - start_ts) < 42 do
    os.execute("sleep 12")
    C.write_file_atomic(LOCK_FILE, tostring(os.time()))
    resp = do_sync()
    loops = loops + 1
end

cleanup()
