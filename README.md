# NetGlass

**NetGlass** is an open-source, lightweight real-time network monitor, per-device analytics dashboard, bandwidth/access controller, and native **Android companion app** built for **OpenWrt** routers (`21.02` through `25.12+`).

Engineered for constrained routers (including 16 MB NOR-flash MIPS/ARM devices), NetGlass pairs a zero-bloat **Lua 5.1** backend (`uHTTPd` CGI + `nlbwmon` + `fw4`/`nftables` & `fw3`/`iptables`) with a modern zero-dependency **PWA Web UI** and a native **Kotlin / Jetpack Compose** Android app.

---

## Highlights (`v3.0.0`)

- **Live Bandwidth & Multi-WAN Ping Monitoring:** Real-time `↓`/`↑` telemetry via `/proc/net/dev` and `hostapd` `ubus`, plus policy-route-safe per-WAN ICMP latency (`8.8.8.8`, `1.1.1.1`, `9.9.9.9`).
- **Per-Device, Per-LAN & Per-SSID Analytics:** Hourly, daily, weekly, monthly, and custom-range charts powered by `nlbwmon`.
- **Unified Device Control Engine:** Internet block, app/domain filters, speed limits (`tc` HTB/SFQ), data quotas, and time schedules — applied to single or multiple devices at once.
- **Flash-Safe Storage & Safe SSH Installer:** Active counters stay in RAM (`/tmp/netglass`) with periodic flushes to `/etc/netglass/data`. The in-app SSH installer updates NetGlass files cleanly (~100 KB) with explicit `sync` and never overwrites system packages unless requested.
- **Cloudflare Remote Access (Global, BYO Endpoint):** Connect securely from outside your home network via your own **Cloudflare Tunnel** (with optional Cloudflare Zero Trust Service Tokens) or the included **Cloudflare Worker + KV Relay** (`cloudflare/`), with automatic Local LAN → Remote HTTPS fallback.
- **Hardened Security Posture:** Strict HTTP security headers (`CSP`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `CORP`), optional constant-time API Token protection for mutating endpoints (`/etc/netglass/auth.token`), biometric lock, and `android:allowBackup="false"`.
- **Global Bilingual Experience:** Full **English & Arabic (RTL/LTR)** support with automatic system/browser language detection and adaptive dark/light themes + icons.

---

## Project Structure

```text
NetGlass/
├── rootfs/
│   ├── etc/init.d/netglass            # procd service definition
│   ├── usr/lib/netglass/
│   │   ├── collector.lua              # Background metrics & policy daemon
│   │   ├── common.lua                 # Shared helpers & storage utilities
│   │   ├── firewall.lua               # Quota, schedule, block & tc enforcement
│   │   ├── fw4-hook.sh                # OpenWrt 22.03–25.12+ fw4 reload hook
│   │   └── cloud-sync.lua             # Optional lightweight Cloudflare Worker sync
│   └── www/
│       ├── cgi-bin/netglass           # Hardened Lua CGI JSON API (+ optional auth)
│       └── netglass/                  # Zero-dependency PWA Web UI (HTML/CSS/JS)
├── android/                           # Native Kotlin + Jetpack Compose (Material 3) app
├── netlify/                           # Zero-config Netlify Blobs relay (works everywhere)
├── cloudflare/                        # Self-hosted Cloudflare Worker + KV relay template
├── deploy.sh                          # Deploy rootfs/ to any OpenWrt router over SSH
└── pull.sh                            # Pull live files from router back into repo
```

---

## Quick Start

### 1. OpenWrt Router Setup
Supported on **OpenWrt 25.12+** (`fw4` / `nftables` + `apk`) and **OpenWrt 21.02–24.10** (`fw3`/`fw4` + `opkg`):

```sh
# On OpenWrt 25.12+ (apk):
apk update
apk add lua luci-lib-nixio luci-lib-jsonc libubus-lua nlbwmon tc-tiny kmod-sched-core iptables-nft ip6tables-nft kmod-ipt-filter iptables-mod-filter
```

Deploy from your computer/phone:
```bash
bash deploy.sh 192.168.1.1
```
Then open `http://192.168.1.1/netglass/` in any browser — or install directly from inside the Android app (**Settings → Install / Update NetGlass on Router (SSH)**).

### 2. Native Android App
Download the latest signed APK from [**GitHub Releases**](https://github.com/Abood08072003/NetGlass/releases/latest):
- 5 swipeable tabs (`Usage`, `Control`, `Networks`, `Live`, `Settings`) with 120 Hz Compose Canvas charts.
- **8 themes** (Aurora, Obsidian OLED, Cyber Telemetry, Daylight, Sunset Velvet, Emerald Bento + Material You Dark/Light) with adaptive launcher icon.
- Background **WorkManager** alerts (with 1-tap *Block Now* action), persistent Live Speed notification, and Home Screen Widget.
- Built-in **In-App Updater** via GitHub Releases.

### 3. Optional API Token Security
To require an API token for mutating actions (rules, kick, rename, merge, flush) over LAN or remote tunnels:
```sh
mkdir -p /etc/netglass
echo "YOUR_STRONG_RANDOM_TOKEN" > /etc/netglass/auth.token
chmod 600 /etc/netglass/auth.token
```
Enter the same token in the Web UI (Settings → API Token) and Android app (Settings → Remote Access & Security).

### 4. Optional Remote Access (Netlify or Cloudflare)
- **Netlify Relay ([`netlify/README.md`](netlify/README.md)) — Easiest (`$0`, Zero KV Setup):** Uses built-in **Netlify Blobs** with zero database/KV bindings, deploys in 3 clicks from GitHub, and works even on ISPs that block `*.workers.dev`.
- **Cloudflare ([`cloudflare/README.md`](cloudflare/README.md)):** Choose **Cloudflare Tunnel (`cloudflared`)** for 1s live control on 64MB+ routers/LAN hosts, or **Cloudflare Worker + KV Relay** for 16MB NOR-flash routers.

---

## License
Open-source under the MIT License.
