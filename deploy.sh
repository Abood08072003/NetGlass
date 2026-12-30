#!/data/user/0/com.agy/files/usr/bin/bash
set -euo pipefail

ROUTER_HOST="${1:-192.168.1.1}"
ROUTER_USER="${ROUTER_USER:-root}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

export HOME="${HOME:-/data/user/0/com.agy/files}"
export PATH="$HOME/usr/bin:$PATH"

SSH_KEY="${SSH_KEY:-$HOME/.ssh/id_ed25519}"
KNOWN_HOSTS="$HOME/.ssh/known_hosts"
SSH_OPTS=(-i "$SSH_KEY" -o "UserKnownHostsFile=$KNOWN_HOSTS" -o "StrictHostKeyChecking=accept-new" -o "BatchMode=yes" -o "ConnectTimeout=10")

if [ ! -d "$SCRIPT_DIR/rootfs" ]; then
  echo "ERROR: rootfs/ directory not found in $SCRIPT_DIR"
  exit 1
fi

echo "==> Deploying NetGlass to ${ROUTER_USER}@${ROUTER_HOST} ..."
# Only pack regular files (never directory entries like ./ or ./etc) with root:root ownership
# so deploying from Android FUSE shared storage never alters system directory permissions on /.
(
  cd "$SCRIPT_DIR/rootfs"
  find . -type f | sort | tar --owner=0 --group=0 --mode=u=rwX,go=rX -cf - -T -
) | ssh "${SSH_OPTS[@]}" "${ROUTER_USER}@${ROUTER_HOST}" '
    set -e
    mkdir -p /www/netglass /www/cgi-bin /usr/lib/netglass /etc/init.d
    rm -f /www/cgi-bin/netglass /www/netglass/app.js /www/netglass/index.html /www/netglass/style.css /www/netglass/manifest.json /www/netglass/icon.svg
    tar -xof - -C /
    chown -R root:root /usr/lib/netglass /www/netglass /www/cgi-bin/netglass /etc/init.d/netglass /etc/init.d/netglass-macguard
    chmod 755 /www/cgi-bin/netglass /usr/lib/netglass/collector.lua /usr/lib/netglass/firewall.lua /usr/lib/netglass/fw4-hook.sh /usr/lib/netglass/cloud-sync.lua /usr/lib/netglass/macguard.uc /etc/init.d/netglass /etc/init.d/netglass-macguard /usr/lib/netglass /www/netglass
    chmod 644 /usr/lib/netglass/common.lua /www/netglass/*
    sync
    if command -v fw4 >/dev/null 2>&1; then
      if [ "$(uci -q get firewall.netglass)" != "include" ]; then
        uci set firewall.netglass=include
        uci set firewall.netglass.type='script'
        uci set firewall.netglass.path='/usr/lib/netglass/fw4-hook.sh'
        uci set firewall.netglass.fw4_compatible='1'
        uci commit firewall
      fi
    elif [ -f /etc/firewall.user ] && ! grep -q "netglass/firewall.lua" /etc/firewall.user; then
      echo "/usr/bin/lua /usr/lib/netglass/firewall.lua apply >/dev/null 2>&1" >> /etc/firewall.user
    fi
    /etc/init.d/netglass enable
    /etc/init.d/netglass restart
    sleep 1
    ps w | grep "[c]ollector.lua" || (echo "WARNING: collector.lua not detected in ps" && exit 1)
  '

echo "==> Deploy complete! Open http://${ROUTER_HOST}/netglass/"
