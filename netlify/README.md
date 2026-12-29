# NetGlass Remote Access via Netlify (`$0/month`, On-Demand Sync + Full Web UI)

Access and control your OpenWrt router from anywhere in the world — **zero terminal commands**, **zero external database/KV setup** (uses built-in **Netlify Blobs** automatically), **On-Demand sync** (zero 20 KB uploads when idle), full hosted Web UI, and works even on ISPs that block `*.workers.dev`.

---

## How On-Demand Sync Works
- **Idle (nobody viewing remotely):** Your router sends only a tiny `GET /api/wake` probe (~100 B). Zero snapshot uploads occur.
- **Active (when you open the app or web UI remotely):** The relay marks the router awake for `150s` (`2.5 min`), and the router immediately pushes live updates every `~12s` and executes any queued control commands, then automatically returns to sleep after you close the app.

---

## 3-Step Browser Setup

1. Open [app.netlify.com](https://app.netlify.com) and sign in with GitHub.
2. Click **Add new project → Import an existing project → GitHub → `NetGlass`**:
   - **Base directory:** `netlify`
   - **Build command:** *(leave empty)*
   - **Publish directory:** `public`
   - Under **Environment variables**, click **Add a variable**:
     - **Key:** `NETGLASS_SECRET`
     - **Value:** any strong password you choose (`8+` characters)
   - Click **Deploy**.
3. Open `https://<your-site>.netlify.app/health` — you should see:
   ```json
   {"ok":true,"service":"netglass-netlify-relay","version":"2.0-ondemand","storage":"netlify-blobs","on_demand":true,"secret_set":true}
   ```

---

## Connect Your OpenWrt Router

```sh
mkdir -p /etc/netglass
cat > /etc/netglass/cloud.json <<'EOF'
{
  "enabled": true,
  "worker_url": "https://<your-site>.netlify.app",
  "token": "<same-NETGLASS_SECRET>"
}
EOF
chmod 600 /etc/netglass/cloud.json

# Test sync once:
/usr/bin/lua /usr/lib/netglass/cloud-sync.lua && echo "SYNC_OK"

# Run every minute via cron:
grep -q "cloud-sync.lua" /etc/crontabs/root 2>/dev/null || echo "* * * * * /usr/bin/lua /usr/lib/netglass/cloud-sync.lua >/dev/null 2>&1" >> /etc/crontabs/root
/etc/init.d/cron enable && /etc/init.d/cron restart
```

Then enter your `https://<your-site>.netlify.app` URL and `NETGLASS_SECRET` in **NetGlass Android → Settings → Remote Access**, or open `https://<your-site>.netlify.app` directly in any browser.
