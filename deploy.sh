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
tar -cf - -C "$SCRIPT_DIR/rootfs" . \
  | ssh "${SSH_OPTS[@]}" "${ROUTER_USER}@${ROUTER_HOST}" '
    set -e
    tar -xf - -C /
    chmod 755 /www/cgi-bin/netglass /usr/lib/netglass/collector.lua /usr/lib/netglass/firewall.lua /etc/init.d/netglass
    chmod 644 /usr/lib/netglass/common.lua /www/netglass/*
    if [ -f /etc/firewall.user ] && ! grep -q "netglass/firewall.lua" /etc/firewall.user; then
      echo "/usr/bin/lua /usr/lib/netglass/firewall.lua apply >/dev/null 2>&1" >> /etc/firewall.user
    fi
    /etc/init.d/netglass enable
    /etc/init.d/netglass restart
    sleep 1
    ps w | grep "[c]ollector.lua" || (echo "WARNING: collector.lua not detected in ps" && exit 1)
  '

echo "==> Deploy complete! Open http://${ROUTER_HOST}/netglass/"
