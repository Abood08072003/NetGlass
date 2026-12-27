# NetGlass Remote Access via Netlify (`$0/month`, Zero KV Setup)

Access and control your OpenWrt router from anywhere in the world — **zero terminal commands**, **zero external database/KV setup** (uses built-in **Netlify Blobs** automatically), and works even on ISPs that block `*.workers.dev`.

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
   {"ok":true,"service":"netglass-netlify-relay","storage":"netlify-blobs","secret_set":true}
   ```

---

## Connect Your OpenWrt Router

```sh
# Ensure curl is installed (OpenWrt 25.12+):
command -v curl || (apk update && apk add curl)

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

Then enter your `https://<your-site>.netlify.app` URL and `NETGLASS_SECRET` in **NetGlass Android → Settings → Remote Access**.
