# NetGlass Remote Access via Cloudflare

Access and control your OpenWrt router from **anywhere in the world** — with zero open ports, full HTTPS encryption, and compatibility with CGNAT ISPs.

Choose the method that fits your hardware:

---

## Option A: Cloudflare Tunnel + Zero Trust Access (Recommended for 64MB+ Routers or LAN PC/Raspberry Pi)

Best for instant real-time control (`1s` live speed + full API):

1. Install `cloudflared` on your OpenWrt router (if `>= 32 MB` free storage) or on any always-on LAN device (Raspberry Pi / PC / NAS).
2. Create a Tunnel in [Cloudflare Zero Trust](https://one.dash.cloudflare.com/) pointing `https://netglass.yourdomain.com` → `http://192.168.1.1:80`.
3. Protect the hostname with a **Cloudflare Access Policy** + create a **Service Token** (`CF-Access-Client-Id` & `CF-Access-Client-Secret`).
4. In **NetGlass Android → Settings → Remote Access (Cloudflare / HTTPS)**:
   - Enter **Remote URL**: `https://netglass.yourdomain.com`
   - Enter **CF-Access-Client-Id** & **CF-Access-Client-Secret** (and optional **NetGlass API Token** if enabled on your router).
   - Enable **Auto Local/Remote Switch** — NetGlass automatically uses fast LAN at home and seamlessly switches to Cloudflare HTTPS when you are on 4G/5G!

---

## Option B: Cloudflare Worker Relay (For Tiny 16MB NOR-Flash Routers — `$0/month`)

Works on routers like Xiaomi MiWiFi Mini (`ramips/mt7620`) that cannot fit `cloudflared`:

1. Create a KV namespace and deploy the Worker:
   ```bash
   cd cloudflare
   npx wrangler kv namespace create NETGLASS_KV
   # Paste the returned namespace ID into wrangler.jsonc
   npx wrangler secret put NETGLASS_SECRET
   npx wrangler deploy
   ```
2. On your OpenWrt router, create `/etc/netglass/cloud.json` (`chmod 600`):
   ```json
   {
     "enabled": true,
     "worker_url": "https://netglass-cloud-relay.<your-subdomain>.workers.dev",
     "token": "<same-NETGLASS_SECRET>"
   }
   ```
3. Run `/usr/bin/lua /usr/lib/netglass/cloud-sync.lua` via cron (e.g. every 1 minute) to push snapshots and execute queued remote rules.
4. In **NetGlass Android → Settings → Remote Access**: enter your Worker URL and API Token!
