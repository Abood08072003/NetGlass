#!/bin/sh
# OpenWrt fw4-compatible firewall reload hook for NetGlass
/usr/bin/lua /usr/lib/netglass/firewall.lua apply >/dev/null 2>&1 || true
