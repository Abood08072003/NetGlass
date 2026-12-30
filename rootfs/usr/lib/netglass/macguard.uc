#!/usr/bin/ucode
// NetGlass Real-Time Randomized MAC Wi-Fi Guard (OpenWrt ucode + ubus + uloop)
// Permanently rejects & kicks locally-administered (randomized/private) MAC addresses
// at the 802.11 authentication/association layer with zero Wi-Fi restarts.

import * as ubus from 'ubus';
import * as uloop from 'uloop';
import * as fs from 'fs';

const RULES_FILE = '/etc/netglass/rules.json';
const STATS_FILE = '/tmp/netglass/macguard_stats.json';
const ALERTS_FILE = '/tmp/netglass/alerts.json';
const BAN_MS = 15000;
const ALERT_COOLDOWN_SEC = 300;
const WLAN_STATUS_AP_UNABLE_TO_HANDLE_NEW_STA = 17;

function is_random_mac(mac) {
	if (type(mac) != 'string' || length(mac) < 2) return false;
	let c = lc(substr(mac, 1, 1));
	return (c == '2' || c == '6' || c == 'a' || c == 'e');
}

function read_json_file(path) {
	let raw = fs.readfile(path);
	if (!raw) return null;
	try {
		return json(raw);
	} catch (e) {
		return null;
	}
}

function write_json_atomic(path, obj) {
	try {
		let tmp = path + '.tmp';
		fs.writefile(tmp, sprintf('%J', obj));
		fs.rename(tmp, path);
	} catch (e) {}
}

function load_guard_cfg() {
	let doc = read_json_file(RULES_FILE);
	let g = (type(doc) == 'object' && type(doc.random_mac_guard) == 'object') ? doc.random_mac_guard : {};
	return {
		enabled: g.enabled == true,
		network: (type(g.network) == 'string' && length(g.network) > 0) ? g.network : 'all',
	};
}

let conn = ubus.connect();
if (!conn) {
	warn("netglass-macguard: failed to connect to ubus\n");
	exit(1);
}

let guard_cfg = load_guard_cfg();
if (!guard_cfg.enabled) {
	conn.disconnect();
	exit(0);
}

let subscribed = {}; // ifname -> { ssid, network, sub }
let last_alert_ts = {}; // mac -> epoch
let kicked_total = 0;
let existing_stats = read_json_file(STATS_FILE);
if (type(existing_stats) == 'object' && type(existing_stats.kicked_total) == 'int') {
	kicked_total = existing_stats.kicked_total;
}

function save_stats() {
	write_json_atomic(STATS_FILE, {
		running: true,
		kicked_total: kicked_total,
		network: guard_cfg.network,
		ifaces: keys(subscribed),
		ts: time(),
	});
}

function record_kick(mac, ssid, net) {
	kicked_total++;
	save_stats();
	let now = time();
	let prev = last_alert_ts[mac] || 0;
	if (now - prev < ALERT_COOLDOWN_SEC) return;
	last_alert_ts[mac] = now;

	let alerts = read_json_file(ALERTS_FILE);
	if (type(alerts) != 'array') alerts = [];
	unshift(alerts, {
		id: 'rm_' + now + '_' + kicked_total,
		type: 'random_mac_kicked',
		mac: mac,
		name: uc(mac),
		ssid: ssid || '',
		network: net || 'all',
		ts: now,
		read: false,
	});
	if (length(alerts) > 100) alerts = slice(alerts, 0, 100);
	write_json_atomic(ALERTS_FILE, alerts);
}

function discover_target_ifaces(target_net) {
	let out = {};
	let ws = conn.call('network.wireless', 'status', {});
	if (type(ws) != 'object') return out;
	for (let rname, radio in ws) {
		if (type(radio) != 'object' || type(radio.interfaces) != 'array') continue;
		for (let iface in radio.interfaces) {
			let ifname = iface?.ifname;
			let cfg = iface?.config || {};
			if (!ifname || cfg.mode != 'ap') continue;
			let net = (type(cfg.network) == 'array' && length(cfg.network) > 0)
				? cfg.network[0]
				: (type(cfg.network) == 'string' ? cfg.network : 'lan');
			if (target_net == 'all' || target_net == net) {
				out[ifname] = {
					ssid: cfg.ssid || ifname,
					network: net,
				};
			}
		}
	}
	return out;
}

function kick_client(ifname, mac, meta) {
	conn.call('hostapd.' + ifname, 'del_client', {
		addr: mac,
		reason: 5,
		deauth: true,
		ban_time: BAN_MS,
	});
	record_kick(mac, meta?.ssid, meta?.network);
}

function sweep_connected_clients() {
	for (let ifname, entry in subscribed) {
		let res = conn.call('hostapd.' + ifname, 'get_clients', {});
		if (type(res) != 'object' || type(res.clients) != 'object') continue;
		for (let mac, _info in res.clients) {
			let lm = lc(mac);
			if (is_random_mac(lm)) {
				kick_client(ifname, lm, entry);
			}
		}
	}
}

function unsubscribe_iface(ifname) {
	let entry = subscribed[ifname];
	if (!entry) return;
	try { conn.call('hostapd.' + ifname, 'notify_response', { notify_response: 0 }); } catch (e) {}
	try { entry.sub.unsubscribe('hostapd.' + ifname); } catch (e) {}
	try { entry.sub.remove(); } catch (e) {}
	delete subscribed[ifname];
}

function attach_iface(ifname, meta) {
	if (subscribed[ifname]) {
		subscribed[ifname].ssid = meta.ssid;
		subscribed[ifname].network = meta.network;
		return;
	}
	let obj_name = 'hostapd.' + ifname;
	let sub = conn.subscriber(
		(req) => {
			let rtype = req.type;
			if (rtype == 'auth' || rtype == 'assoc') {
				let addr = lc(req.data?.address || '');
				if (is_random_mac(addr)) {
					// Schedule immediate ban_time enforcement outside synchronous notify callback
					uloop.timer(20, () => {
						kick_client(ifname, addr, meta);
					});
					return WLAN_STATUS_AP_UNABLE_TO_HANDLE_NEW_STA;
				}
			}
			return 0;
		},
		() => {
			// hostapd object disappeared (e.g., radio restart); sweep timer will re-attach cleanly
			delete subscribed[ifname];
		}
	);
	if (!sub) return;
	if (!sub.subscribe(obj_name)) {
		try { sub.remove(); } catch (e) {}
		return;
	}
	conn.call(obj_name, 'notify_response', { notify_response: 1 });
	subscribed[ifname] = {
		ssid: meta.ssid,
		network: meta.network,
		sub: sub,
	};
}

function sync_subscriptions() {
	guard_cfg = load_guard_cfg();
	if (!guard_cfg.enabled) {
		cleanup_and_exit();
		return;
	}
	let targets = discover_target_ifaces(guard_cfg.network);
	// Detach interfaces no longer targeted
	for (let ifname in keys(subscribed)) {
		if (!targets[ifname]) {
			unsubscribe_iface(ifname);
		}
	}
	// Attach newly available or restarted hostapd interfaces
	let active_objs = {};
	for (let name in (conn.list() || [])) {
		if (index(name, 'hostapd.') == 0) {
			active_objs[name] = true;
		}
	}
	for (let ifname, meta in targets) {
		if (active_objs['hostapd.' + ifname]) {
			attach_iface(ifname, meta);
		}
	}
	sweep_connected_clients();
	save_stats();
}

function cleanup_and_exit() {
	for (let ifname in keys(subscribed)) {
		unsubscribe_iface(ifname);
	}
	write_json_atomic(STATS_FILE, {
		running: false,
		kicked_total: kicked_total,
		network: guard_cfg.network,
		ifaces: [],
		ts: time(),
	});
	try { conn.disconnect(); } catch (e) {}
	uloop.end();
}

uloop.init();
uloop.signal('SIGTERM', cleanup_and_exit);
uloop.signal('SIGINT', cleanup_and_exit);
uloop.signal('SIGHUP', sync_subscriptions);

sync_subscriptions();

// Periodic 10s reconciliation: catches radio restarts (phy1 -> phy2) and any edge cases
let ticker;
ticker = uloop.timer(10000, () => {
	sync_subscriptions();
	ticker.set(10000);
});

uloop.run();
