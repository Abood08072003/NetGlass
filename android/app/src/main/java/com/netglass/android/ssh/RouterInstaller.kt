package com.netglass.android.ssh

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Properties
import java.util.concurrent.TimeUnit

object RouterInstaller {

    private const val RAW_BASE = "https://raw.githubusercontent.com/Abood08072003/NetGlass/main/rootfs"

    private val CORE_FILES = listOf(
        "www/cgi-bin/netglass",
        "usr/lib/netglass/common.lua",
        "usr/lib/netglass/collector.lua",
        "usr/lib/netglass/firewall.lua",
        "usr/lib/netglass/fw4-hook.sh",
        "usr/lib/netglass/cloud-sync.lua",
        "usr/lib/netglass/macguard.uc",
        "etc/init.d/netglass",
        "etc/init.d/netglass-macguard",
    )

    private val WEB_FILES = listOf(
        "www/netglass/index.html",
        "www/netglass/app.js",
        "www/netglass/style.css",
        "www/netglass/manifest.json",
        "www/netglass/icon.svg",
    )

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun installOrUpdate(
        host: String,
        port: Int,
        user: String,
        password: String,
        privateKeyPem: String,
        includeWebUi: Boolean,
        installPackages: Boolean = false,
        onLog: (String) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanHost = host.trim().ifEmpty { "192.168.1.1" }
        val cleanUser = user.trim().ifEmpty { "root" }
        var session: com.jcraft.jsch.Session? = null
        try {
            // 1. Download ONLY the tiny rootfs/ files (~100 KB total) on the phone first!
            // This avoids downloading the huge GitHub tarball on the router and works even if router's main table has no direct WAN!
            val targetFiles = if (includeWebUi) CORE_FILES + WEB_FILES else CORE_FILES
            onLog("==> Downloading ${targetFiles.size} NetGlass files (~100 KB) on phone...")
            val downloaded = LinkedHashMap<String, ByteArray>()
            var totalBytes = 0
            for (rel in targetFiles) {
                val req = Request.Builder().url("$RAW_BASE/$rel").get().build()
                val bytes = http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw RuntimeException("HTTP ${resp.code} fetching $rel")
                    }
                    resp.body?.bytes() ?: ByteArray(0)
                }
                if (bytes.isEmpty()) {
                    throw RuntimeException("Downloaded file is empty: $rel")
                }
                downloaded[rel] = bytes
                totalBytes += bytes.size
            }
            onLog("✓ Downloaded ${targetFiles.size} files (${totalBytes / 1024} KB total) & verified")

            // 2. Connect to router via SSH
            onLog("==> Connecting to $cleanUser@$cleanHost:$port ...")
            val jsch = JSch()
            if (privateKeyPem.isNotBlank()) {
                jsch.addIdentity(
                    "netglass_key",
                    privateKeyPem.trim().toByteArray(Charsets.UTF_8),
                    null,
                    null,
                )
            }
            session = jsch.getSession(cleanUser, cleanHost, port)
            if (privateKeyPem.isBlank()) {
                session.setPassword(password)
            }
            val cfg = Properties().apply {
                put("StrictHostKeyChecking", "no")
                put("PreferredAuthentications", if (privateKeyPem.isNotBlank()) "publickey" else "password,keyboard-interactive,none")
            }
            session.setConfig(cfg)
            session.connect(12_000)
            onLog("✓ SSH connected successfully")

            // 3. Stage files into /tmp/ng_install via base64 chunks + run safe flash-synced install script
            val script = buildInstallScript(downloaded, includeWebUi, installPackages)
            val channel = session.openChannel("exec") as ChannelExec
            channel.setCommand("sh -s")
            val stdin = channel.outputStream
            val stdout = BufferedReader(InputStreamReader(channel.inputStream))
            val stderr = BufferedReader(InputStreamReader(channel.errStream))
            channel.connect(12_000)

            stdin.write(script.toByteArray(Charsets.UTF_8))
            stdin.flush()
            stdin.close()

            var line: String?
            while (stdout.readLine().also { line = it } != null) {
                onLog(line!!)
            }
            while (stderr.readLine().also { line = it } != null) {
                onLog("! ${line!!}")
            }

            while (!channel.isClosed) {
                Thread.sleep(100)
            }
            val code = channel.exitStatus
            channel.disconnect()
            if (code == 0) {
                onLog("✓ NetGlass updated & synced safely to flash!")
                true
            } else {
                onLog("✗ Installer exited with code $code")
                false
            }
        } catch (e: Exception) {
            onLog("✗ Error: ${e.message ?: e.javaClass.simpleName}")
            false
        } finally {
            runCatching { session?.disconnect() }
        }
    }

    private fun buildInstallScript(
        files: Map<String, ByteArray>,
        includeWebUi: Boolean,
        installPackages: Boolean,
    ): String {
        val minKb = if (installPackages) 1536 else 512
        val sb = StringBuilder()
        sb.appendLine("set -e")
        sb.appendLine("echo \"==> Detecting OpenWrt & checking flash space...\"")
        sb.appendLine("if [ -f /etc/openwrt_release ]; then")
        sb.appendLine("  . /etc/openwrt_release")
        sb.appendLine("  echo \"OpenWrt: \${DISTRIB_DESCRIPTION:-unknown}\"")
        sb.appendLine("fi")
        sb.appendLine("AVAIL_KB=\$(df -k /overlay 2>/dev/null | awk 'NR==2 {print \$4}')")
        sb.appendLine("if [ -n \"\$AVAIL_KB\" ] && [ \"\$AVAIL_KB\" -lt $minKb ]; then")
        sb.appendLine("  echo \"✗ Not enough free space on /overlay (\${AVAIL_KB} KB < $minKb KB). Aborting safely.\"")
        sb.appendLine("  exit 1")
        sb.appendLine("fi")
        sb.appendLine("echo \"✓ Flash free space OK (\${AVAIL_KB:-?} KB available)\"")

        if (installPackages) {
            sb.appendLine("""
echo "==> Checking missing packages (skipping already-installed)..."
if command -v apk >/dev/null 2>&1; then
  PKGS="lua luci-lib-nixio luci-lib-jsonc libubus-lua nlbwmon tc-tiny kmod-sched-core iptables-nft ip6tables-nft kmod-ipt-filter iptables-mod-filter"
  MISSING=""
  for p in ${'$'}PKGS; do
    apk info -e "${'$'}p" >/dev/null 2>&1 || MISSING="${'$'}MISSING ${'$'}p"
  done
  if [ -n "${'$'}MISSING" ]; then
    echo "==> Installing missing via apk:${'$'}MISSING"
    apk update
    apk add ${'$'}MISSING
    echo "==> Syncing JFFS2 flash after package install..."
    sync; sleep 2; sync
  else
    echo "✓ All required apk packages are already installed (0 flash writes)"
  fi
elif command -v opkg >/dev/null 2>&1; then
  PKGS="lua luci-lib-nixio luci-lib-jsonc libubus-lua nlbwmon tc-tiny kmod-sched-core"
  MISSING=""
  for p in ${'$'}PKGS; do
    opkg status "${'$'}p" 2>/dev/null | grep -q "Status:.*installed" || MISSING="${'$'}MISSING ${'$'}p"
  done
  if [ -n "${'$'}MISSING" ]; then
    echo "==> Installing missing via opkg:${'$'}MISSING"
    opkg update
    opkg install ${'$'}MISSING || true
    sync; sleep 2; sync
  else
    echo "✓ All required opkg packages are already installed"
  fi
fi
""".trimIndent())
        } else {
            sb.appendLine("""
echo "==> Safe file-only update mode (skipping apk/kernel modules)"
if ! command -v lua >/dev/null 2>&1; then
  echo "✗ lua is not installed yet! Enable 'Install Missing Packages' first."
  exit 1
fi
""".trimIndent())
        }

        sb.appendLine("echo \"==> Staging verified files in /tmp/ng_install...\"")
        sb.appendLine("rm -rf /tmp/ng_install")
        sb.appendLine("mkdir -p /tmp/ng_install/www/cgi-bin /tmp/ng_install/www/netglass /tmp/ng_install/usr/lib/netglass /tmp/ng_install/etc/init.d")

        for ((rel, bytes) in files) {
            val text = bytes.toString(Charsets.UTF_8).replace("\r\n", "\n")
            val eofToken = "NG_EOF_${rel.hashCode().toUInt().toString(16)}"
            sb.appendLine("cat <<'$eofToken' > '/tmp/ng_install/$rel'")
            sb.append(text)
            if (!text.endsWith("\n")) sb.append('\n')
            sb.appendLine(eofToken)
            sb.appendLine("[ -s '/tmp/ng_install/$rel' ] || { echo '✗ Empty staged file: $rel'; exit 1; }")
        }

        sb.appendLine("""
echo "==> Installing files safely..."
[ -x /etc/init.d/netglass ] && /etc/init.d/netglass stop >/dev/null 2>&1 || true
mkdir -p /www/cgi-bin /usr/lib/netglass /etc/init.d /etc/netglass/data
cp -f /tmp/ng_install/www/cgi-bin/netglass /www/cgi-bin/netglass
cp -f /tmp/ng_install/usr/lib/netglass/* /usr/lib/netglass/
cp -f /tmp/ng_install/etc/init.d/netglass /etc/init.d/netglass
cp -f /tmp/ng_install/etc/init.d/netglass-macguard /etc/init.d/netglass-macguard
chown -R root:root /usr/lib/netglass /www/cgi-bin/netglass /etc/init.d/netglass /etc/init.d/netglass-macguard
chmod 755 /www/cgi-bin/netglass /usr/lib/netglass/collector.lua /usr/lib/netglass/firewall.lua /usr/lib/netglass/fw4-hook.sh /usr/lib/netglass/cloud-sync.lua /usr/lib/netglass/macguard.uc /etc/init.d/netglass /etc/init.d/netglass-macguard
chmod 644 /usr/lib/netglass/common.lua
""".trimIndent())

        if (includeWebUi) {
            sb.appendLine("""
mkdir -p /www/netglass
cp -f /tmp/ng_install/www/netglass/* /www/netglass/
chown -R root:root /www/netglass
chmod 644 /www/netglass/*
""".trimIndent())
        }

        sb.appendLine("""
rm -rf /tmp/ng_install

echo "==> Registering firewall hook..."
if command -v fw4 >/dev/null 2>&1; then
  if [ "${'$'}(uci -q get firewall.netglass)" != "include" ]; then
    uci set firewall.netglass=include
    uci set firewall.netglass.type='script'
    uci set firewall.netglass.path='/usr/lib/netglass/fw4-hook.sh'
    uci set firewall.netglass.fw4_compatible='1'
    uci commit firewall
  fi
elif [ -f /etc/firewall.user ] && ! grep -q "netglass/firewall.lua" /etc/firewall.user; then
  echo "/usr/bin/lua /usr/lib/netglass/firewall.lua apply >/dev/null 2>&1" >> /etc/firewall.user
fi

echo "==> Flushing flash write buffers (sync)..."
sync; sleep 1; sync

echo "==> Starting services..."
[ -x /etc/init.d/nlbwmon ] && /etc/init.d/nlbwmon enable && (/etc/init.d/nlbwmon running || /etc/init.d/nlbwmon start) || true
/etc/init.d/netglass enable
/etc/init.d/netglass restart
sleep 2
echo "==> Verifying API..."
uclient-fetch -qO- "http://127.0.0.1/cgi-bin/netglass?action=live" | head -c 160
echo ""
""".trimIndent())

        return sb.toString()
    }
}
