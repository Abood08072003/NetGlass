# NetGlass

**NetGlass** is a lightweight, real-time network traffic monitor, per-device analytics dashboard, and bandwidth/access control web app built specifically for **OpenWrt** routers.

It is designed for resource-constrained routers (such as MIPS devices with limited RAM and flash storage) using pure **Lua 5.1** on the backend and a responsive, zero-dependency Arabic glassmorphism **PWA** on the frontend.

---

## Features
- **Live Bandwidth Monitoring:** 2-second zero-fork live sampling via `/proc/net/dev` and `hostapd` `ubus`.
- **Per-Device & Per-Network Analytics:** Hourly and daily traffic breakdowns powered by `nlbwmon` accounting.
- **Flash-Safe RAM Storage:** Active stats live in `/tmp/netglass` (RAM) and flush periodically to persistent storage (`/etc/netglass/data`).
- **Device Control & Policies:** Per-device blocking, quotas, and time schedules enforced via `iptables` (`firewall.lua`).
- **Mobile-First PWA:** Installable web app accessible at `http://<router-ip>/netglass/`.

## Project Structure
```text
NetGlass/
├── rootfs/
│   ├── etc/init.d/netglass          # procd service definition
│   ├── usr/lib/netglass/
│   │   ├── collector.lua            # Background metrics & policy daemon
│   │   ├── common.lua               # Shared helpers & storage utilities
│   │   └── firewall.lua             # Quota, schedule & block enforcement
│   └── www/
│       ├── cgi-bin/netglass         # uHTTPd Lua CGI JSON API
│       └── netglass/                # Frontend PWA (HTML/CSS/JS/SVG)
├── deploy.sh                        # Deploy local changes to OpenWrt router
├── pull.sh                          # Pull live files from router into repo
└── AGENTS.md                        # Antigravity dev/deploy/GitHub workflow rules
```

## Requirements (OpenWrt)
- **OpenWrt 25.12+** (`fw4` / `nftables` + `apk`) — also backwards-compatible with OpenWrt 21.02+ (`fw3` / `iptables`).
- Required packages on OpenWrt 25.12+:
  ```sh
  apk update
  apk add lua luci-lib-nixio luci-lib-jsonc libubus-lua nlbwmon tc-tiny kmod-sched-core iptables-nft ip6tables-nft kmod-ipt-filter iptables-mod-filter
  ```
- SSH access to the router (`root@192.168.1.1`).

## Quick Install / Deploy
```bash
bash deploy.sh 192.168.1.1
```
Then open: `http://192.168.1.1/netglass/`

## Pull Changes from Router
If you edited files directly on the router and want to sync them back to this repository:
```bash
bash pull.sh 192.168.1.1
```

## Native Android App (`android/`)
A native **Kotlin + Jetpack Compose (Material 3)** Android companion app lives in `android/` featuring:
- All 5 tabs (`Usage`, `Control`, `Networks`, `Live`, `Settings`) with native Compose Canvas charts.
- Multi-device **Add Control Rule** sheet (Internet, Apps/Domains, Speed Limit, Quota, Time Schedule).
- **8 themes** (Aurora, Obsidian OLED, Cyber Telemetry, Daylight, Sunset Velvet, Emerald Bento + **Material You Dark/Light**).
- Background **WorkManager** alert notifications & **Home Screen Widget** (`↓`/`↑` live speeds & today's total).
- 1-tap **SSH Install / Update NetGlass Engine & Web UI** directly from GitHub onto any OpenWrt router.
- Automated APK builds via **GitHub Actions** (`.github/workflows/build-android.yml`).
