package com.netglass.android.ssh

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Properties

object RouterInstaller {

    suspend fun installOrUpdate(
        host: String,
        port: Int,
        user: String,
        password: String,
        privateKeyPem: String,
        includeWebUi: Boolean,
        onLog: (String) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanHost = host.trim().ifEmpty { "192.168.1.1" }
        val cleanUser = user.trim().ifEmpty { "root" }
        var session: com.jcraft.jsch.Session? = null
        try {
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

            val script = buildInstallScript(includeWebUi)
            val channel = session.openChannel("exec") as ChannelExec
            channel.setCommand(script)
            channel.inputStream = null
            val stdout = BufferedReader(InputStreamReader(channel.inputStream))
            val stderr = BufferedReader(InputStreamReader(channel.errStream))
            channel.connect(12_000)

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
                onLog("✓ NetGlass installed/updated successfully!")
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

    private fun buildInstallScript(includeWebUi: Boolean): String = """
set -e
echo "==> Detecting OpenWrt version & package manager..."
if [ -f /etc/openwrt_release ]; then
  . /etc/openwrt_release
  echo "OpenWrt: ${'$'}{DISTRIB_DESCRIPTION:-unknown}"
fi

if command -v apk >/dev/null 2>&1; then
  echo "==> Installing dependencies via apk..."
  apk update
  apk add lua luci-lib-nixio luci-lib-jsonc libubus-lua nlbwmon tc-tiny kmod-sched-core iptables-nft ip6tables-nft kmod-ipt-filter iptables-mod-filter
elif command -v opkg >/dev/null 2>&1; then
  echo "==> Installing dependencies via opkg..."
  opkg update
  opkg install lua luci-lib-nixio luci-lib-jsonc libubus-lua nlbwmon tc-tiny kmod-sched-core || true
fi

echo "==> Downloading latest NetGlass from GitHub..."
rm -rf /tmp/ng_install && mkdir -p /tmp/ng_install
URL="https://github.com/Abood08072003/NetGlass/archive/refs/heads/main.tar.gz"
if command -v uclient-fetch >/dev/null 2>&1; then
  uclient-fetch -qO /tmp/ng_install/main.tar.gz "${'$'}URL"
elif command -v curl >/dev/null 2>&1; then
  curl -fsSL -o /tmp/ng_install/main.tar.gz "${'$'}URL"
else
  wget -qO /tmp/ng_install/main.tar.gz "${'$'}URL"
fi

echo "==> Extracting files safely (preserving system dir permissions)..."
tar -xzf /tmp/ng_install/main.tar.gz -C /tmp/ng_install
SRC="/tmp/ng_install/NetGlass-main/rootfs"
mkdir -p /www/cgi-bin /usr/lib/netglass /etc/init.d /etc/netglass/data
cp -f "${'$'}SRC/www/cgi-bin/netglass" /www/cgi-bin/netglass
cp -f "${'$'}SRC/usr/lib/netglass/"* /usr/lib/netglass/
cp -f "${'$'}SRC/etc/init.d/netglass" /etc/init.d/netglass
${if (includeWebUi) "mkdir -p /www/netglass && cp -f \"\$SRC/www/netglass/\"* /www/netglass/" else "echo 'Skipping Web UI (engine-only mode)'"}
chown -R root:root /usr/lib/netglass /www/cgi-bin/netglass /etc/init.d/netglass ${if (includeWebUi) "/www/netglass" else ""}
chmod 755 /www/cgi-bin/netglass /usr/lib/netglass/collector.lua /usr/lib/netglass/firewall.lua /usr/lib/netglass/fw4-hook.sh /etc/init.d/netglass
chmod 644 /usr/lib/netglass/common.lua ${if (includeWebUi) "/www/netglass/*" else ""}
rm -rf /tmp/ng_install

echo "==> Registering firewall hook..."
if command -v fw4 >/dev/null 2>&1; then
  uci set firewall.netglass=include
  uci set firewall.netglass.type='script'
  uci set firewall.netglass.path='/usr/lib/netglass/fw4-hook.sh'
  uci set firewall.netglass.fw4_compatible='1'
  uci commit firewall
elif [ -f /etc/firewall.user ] && ! grep -q "netglass/firewall.lua" /etc/firewall.user; then
  echo "/usr/bin/lua /usr/lib/netglass/firewall.lua apply >/dev/null 2>&1" >> /etc/firewall.user
fi

echo "==> Starting services..."
/etc/init.d/nlbwmon enable && /etc/init.d/nlbwmon restart || true
/etc/init.d/netglass enable && /etc/init.d/netglass restart
sleep 2
echo "==> Verifying API..."
uclient-fetch -qO- "http://127.0.0.1/cgi-bin/netglass?action=live" | head -c 160
echo ""
""".trimIndent()
}
