# NetGlass Project Rules & Auto-Sync Workflow

## Project Overview
- **Repository:** `https://github.com/Abood08072003/NetGlass` (**PUBLIC** repository)
- **Target Device:** OpenWrt 25.12.7 router at `root@192.168.1.1` (Xiaomi MiWiFi Mini, MIPS `ramips/mt7620`, `fw4` / `nftables`, `apk`, limited RAM/flash)
- **Local Workspace:** `/storage/emulated/0/Documents/NetGlass`
- **Source Layout:** All router files live under `rootfs/` mirroring OpenWrt paths:
  - `rootfs/www/netglass/` → `/www/netglass/` (Frontend PWA: HTML/CSS/JS)
  - `rootfs/www/cgi-bin/netglass` → `/www/cgi-bin/netglass` (Lua 5.1 CGI API)
  - `rootfs/usr/lib/netglass/` → `/usr/lib/netglass/` (`collector.lua`, `common.lua`, `firewall.lua`)
  - `rootfs/etc/init.d/netglass` → `/etc/init.d/netglass` (procd service)

## Technical Constraints
- Backend runs on **Lua 5.1** (`nixio`, `luci.jsonc`) with low RAM and minimal flash writes (keep frequent writes in `/tmp/netglass`, flush periodically to `/etc/netglass/data`).
- Always preserve executable bits on router files during deploy (`deploy.sh` handles this automatically since Android shared storage does not preserve Unix `+x` bits).

## Public Repo Privacy Rule (MANDATORY)
- This GitHub repository is **PUBLIC**.
- **NEVER** commit `/etc/netglass/` personal data (`aliases.json`, `rules.json`, `state.json`, `alerts.json`, `hourly/*.tsv`, `nlbw_backup/`), real MAC addresses, personal device names, router passwords, or SSH keys.

## Mandatory Development, Deploy & GitHub Sync Workflow
Whenever we finish implementing a feature, fix, or improvement to NetGlass together:
1. **Edit** the files inside `/storage/emulated/0/Documents/NetGlass/rootfs/`.
2. **Deploy & Verify on Router:** Run `bash /storage/emulated/0/Documents/NetGlass/deploy.sh` (unless the user explicitly asks not to deploy yet or is away from the router network) and verify the Lua syntax / service / endpoint works.
3. **Automatically Update GitHub:** After verifying the changes, commit and push them to `origin main` using Android-safe Git environment variables:
   ```bash
   export HOME="/data/user/0/com.agy/files"
   export PATH="$HOME/usr/bin:$PATH"
   export GIT_CONFIG_NOSYSTEM=1
   export GIT_EXEC_PATH="$HOME/usr/libexec/git-core"
   export GIT_TEMPLATE_DIR="$HOME/usr/share/git-core/templates"
   export GIT_SSL_CAINFO="$HOME/usr/etc/tls/cert.pem"
   export GIT_TERMINAL_PROMPT=0
   export GIT_ASKPASS="$HOME/.agy-backup/git-askpass.sh"
   cd /storage/emulated/0/Documents/NetGlass
   git add -A
   git commit -m "<clear descriptive message>"
   git -c credential.helper= -c credential.https://github.com.helper= push origin main
   ```
4. Report the commit hash and confirm both router deployment and GitHub push succeeded.
