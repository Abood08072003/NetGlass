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

mkdir -p "$SCRIPT_DIR/rootfs"
echo "==> Pulling NetGlass source files from ${ROUTER_USER}@${ROUTER_HOST} ..."
ssh "${SSH_OPTS[@]}" "${ROUTER_USER}@${ROUTER_HOST}" \
  'tar -cf - -C / www/netglass www/cgi-bin/netglass usr/lib/netglass etc/init.d/netglass' \
  | tar -xf - -C "$SCRIPT_DIR/rootfs"

echo "==> Pull complete into $SCRIPT_DIR/rootfs"
