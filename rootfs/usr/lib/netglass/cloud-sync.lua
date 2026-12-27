#!/usr/bin/lua
-- NetGlass Optional Cloudflare Worker Sync Helper (~2.5 KB, zero overhead when /etc/netglass/cloud.json is absent)
-- Syncs live router snapshots to a user's private Cloudflare Worker and applies queued remote commands.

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
local token = cfg.token or ""
if not worker_url:match("^https://[a-zA-Z0-9%.%-_/:]+$") or #token < 8 then
    os.exit(0)
end

-- Simple stale-safe lockfile in RAM so overlapping cron ticks never pile up
local LOCK_FILE = "/tmp/netglass/cloud_sync.lock"
fs.mkdirr("/tmp/netglass")
local st = fs.stat(LOCK_FILE)
if st and (os.time() - (st.mtime or 0)) < 50 then
    os.exit(0)
end
C.write_file_atomic(LOCK_FILE, tostring(os.time()))

local function cleanup()
    pcall(fs.unlink, LOCK_FILE)
end

local function fetch_local(qs)
    local p = io.popen("uclient-fetch -q -T 8 -O - 'http://127.0.0.1/cgi-bin/netglass?" .. qs .. "' 2>/dev/null")
    if not p then return nil end
    local raw = p:read("*a")
    p:close()
    if not raw or raw == "" then return nil end
    return jsonc.parse(raw)
end

local payload = {
    summary = fetch_local("action=summary&period=day&net=all"),
    live = fetch_local("action=live"),
    rules = fetch_local("action=rules"),
    ping = fetch_local("action=ping"),
    alerts = fetch_local("action=alerts"),
}

-- Skip push if local API returned nothing (e.g., mid-boot)
if not payload.live and not payload.summary then
    cleanup()
    os.exit(0)
end

local body_file = "/tmp/netglass/cloud_sync_body.json"
local resp_file = "/tmp/netglass/cloud_sync_resp.json"
C.write_json(body_file, payload)

local safe_tok = token:gsub("'", "")
local has_curl = (os.execute("command -v curl >/dev/null 2>&1") == 0)
local cmd
if has_curl then
    cmd = string.format(
        "curl -fsS --max-time 12 -X POST '%s/api/sync' -H 'Content-Type: application/json' -H 'X-NetGlass-Token: %s' --data-binary '@%s' -o '%s' 2>/dev/null",
        worker_url, safe_tok, body_file, resp_file
    )
else
    cmd = string.format(
        "uclient-fetch -q -T 12 --header='Content-Type: application/json' --header='X-NetGlass-Token: %s' --post-file='%s' -O '%s' '%s/api/sync' 2>/dev/null",
        safe_tok, body_file, resp_file, worker_url
    )
end

if os.execute(cmd) ~= 0 then
    cleanup()
    os.exit(1)
end

local resp = C.read_json(resp_file)
if type(resp) == "table" and type(resp.commands) == "table" then
    local local_tok = (C.read_file("/etc/netglass/auth.token") or ""):gsub("^%s+", ""):gsub("%s+$", "")
    local safe_ltok = local_tok:gsub("'", "")
    for _, c in ipairs(resp.commands) do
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

cleanup()
