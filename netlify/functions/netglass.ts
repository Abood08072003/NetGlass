import type { Context } from "@netlify/functions";
import { getStore } from "@netlify/blobs";
import crypto from "node:crypto";

interface QueuedCommand {
  id: string;
  action: string;
  params: Record<string, string>;
  created_at: number;
}

interface ControlState {
  last_client_seen: number;
  last_sync: number;
  has_commands: boolean;
  has_snapshot: boolean;
}

type SnapshotKey = "summary" | "live" | "rules" | "ping" | "alerts";

interface SnapshotBundle {
  summary?: unknown;
  live?: unknown;
  rules?: unknown;
  ping?: unknown;
  alerts?: unknown;
  ts: number;
}

const WAKE_TTL_SECONDS = 150;
const CLIENT_TOUCH_THROTTLE_SECONDS = 20;
const SNAPSHOT_KEYS: readonly SnapshotKey[] = ["summary", "live", "rules", "ping", "alerts"];

const SECURITY_HEADERS: Record<string, string> = {
  "Content-Type": "application/json; charset=utf-8",
  "Cache-Control": "no-store",
  "X-Content-Type-Options": "nosniff",
  "X-Frame-Options": "DENY",
  "Referrer-Policy": "no-referrer",
  "Cross-Origin-Resource-Policy": "same-origin",
};

const MUTATING_ACTIONS = new Set([
  "save_rule",
  "toggle_rule",
  "delete_rule",
  "set_random_mac_guard",
  "kick",
  "rename",
  "merge",
  "unmerge",
  "alerts_read",
  "alerts_clear",
  "flush",
]);

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: SECURITY_HEADERS });
}

function verifySecret(request: Request, secret: string): boolean {
  if (!secret || secret.length < 8) return false;
  const headerTok =
    request.headers.get("X-NetGlass-Token") ||
    (request.headers.get("Authorization") || "").replace(/^Bearer\s+/i, "").trim();
  if (!headerTok) return false;

  const a = Buffer.from(headerTok, "utf8");
  const b = Buffer.from(secret, "utf8");
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

function computeWake(ctrl: ControlState, now: number): { active: boolean; ttl: number } {
  const lastSeen = Number(ctrl.last_client_seen || 0);
  const elapsed = now - lastSeen;
  const active = lastSeen > 0 && elapsed < WAKE_TTL_SECONDS;
  const ttl = active ? Math.max(0, WAKE_TTL_SECONDS - elapsed) : 0;
  return { active, ttl };
}

async function readControl(store: ReturnType<typeof getStore>): Promise<ControlState> {
  try {
    const raw = await store.get("state:control");
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<ControlState>;
      return {
        last_client_seen: Number(parsed.last_client_seen || 0),
        last_sync: Number(parsed.last_sync || 0),
        has_commands: Boolean(parsed.has_commands),
        has_snapshot: Boolean(parsed.has_snapshot),
      };
    }
  } catch {
    // Fallback to clean state if blob is unreadable
  }
  return { last_client_seen: 0, last_sync: 0, has_commands: false, has_snapshot: false };
}

async function readQueue(store: ReturnType<typeof getStore>): Promise<QueuedCommand[]> {
  try {
    const raw = await store.get("queue:commands");
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) return parsed as QueuedCommand[];
    }
  } catch {
    // Ignore corrupted queue
  }
  return [];
}

export default async function handler(request: Request, _context: Context): Promise<Response> {
  const url = new URL(request.url);
  const path = url.pathname;
  const secret = (process.env.NETGLASS_SECRET || "").trim();
  const action = url.searchParams.get("action") || "";

  // 1. Public health check
  if (
    path === "/health" ||
    (request.method === "GET" && !action && path.includes("netglass") && !path.startsWith("/cgi-bin") && !path.startsWith("/api/"))
  ) {
    return json({
      ok: true,
      service: "netglass-netlify-relay",
      version: "2.1-ondemand-strong",
      storage: "netlify-blobs-strong",
      on_demand: true,
      secret_set: secret.length >= 8,
    });
  }

  // 2. Auth status check for Web UI login gate (does not leak any data)
  if ((path === "/cgi-bin/netglass" || path === "/api/netglass") && action === "auth_status") {
    return json({
      auth_required: true,
      authenticated: verifySecret(request, secret),
      mode: "cloud-ondemand",
    });
  }

  // All remaining endpoints require valid secret token
  if (!verifySecret(request, secret)) {
    return json({ error: "unauthorized", auth_required: true }, 401);
  }

  const store = getStore({ name: "netglass-relay", consistency: "strong" });
  const now = Math.floor(Date.now() / 1000);

  // 3. Router On-Demand Wake Probe (1 tiny blob read when idle -> zero 20KB upload!)
  if (request.method === "GET" && path === "/api/wake") {
    const ctrl = await readControl(store);
    const { active, ttl } = computeWake(ctrl, now);
    const needInitial = !ctrl.has_snapshot || ctrl.last_sync === 0;
    return json({
      ok: true,
      active,
      ttl,
      has_commands: ctrl.has_commands,
      need_initial: needInitial,
      last_sync: ctrl.last_sync,
    });
  }

  // 4. Router Sync: store combined snapshot bundle in 1 blob + drain pending commands
  if (request.method === "POST" && (path === "/api/sync" || path.endsWith("/netglass"))) {
    const len = Number(request.headers.get("content-length") || "0");
    if (len > 512_000) return json({ error: "payload_too_large" }, 413);

    let payload: Record<string, unknown>;
    try {
      payload = (await request.json()) as Record<string, unknown>;
    } catch {
      return json({ error: "invalid_json" }, 400);
    }

    const [ctrl, commands] = await Promise.all([readControl(store), readQueue(store)]);

    const bundle: SnapshotBundle = { ts: now };
    for (const key of SNAPSHOT_KEYS) {
      if (payload[key] !== undefined && payload[key] !== null) {
        bundle[key] = payload[key];
      }
    }

    const nextCtrl: ControlState = {
      last_client_seen: ctrl.last_client_seen,
      last_sync: now,
      has_commands: false,
      has_snapshot: true,
    };

    const writes: Promise<unknown>[] = [
      store.set("snap:all", JSON.stringify(bundle)),
      store.set("state:control", JSON.stringify(nextCtrl)),
    ];
    if (commands.length > 0) {
      writes.push(store.set("queue:commands", "[]"));
    }
    await Promise.all(writes);

    const { active, ttl } = computeWake(nextCtrl, now);
    return json({ ok: true, ts: now, active, ttl, commands });
  }

  // 5. Client API (100% compatible with NetGlass Android & Web `/cgi-bin/netglass?action=...`)
  if (path === "/cgi-bin/netglass" || path === "/api/netglass" || action !== "") {
    const act = action || "summary";
    const ctrl = await readControl(store);
    const { active: wasActive } = computeWake(ctrl, now);

    // Read-only snapshot actions
    if ((SNAPSHOT_KEYS as readonly string[]).includes(act)) {
      const shouldTouch = !wasActive || now - ctrl.last_client_seen >= CLIENT_TOUCH_THROTTLE_SECONDS;
      const tasks: [Promise<string | null>, Promise<unknown>] = [
        store.get("snap:all"),
        shouldTouch
          ? store.set("state:control", JSON.stringify({ ...ctrl, last_client_seen: now }))
          : Promise.resolve(),
      ];
      const [rawBundle] = await Promise.all(tasks);

      if (rawBundle) {
        try {
          const parsed = JSON.parse(rawBundle) as SnapshotBundle;
          const val = parsed[act as SnapshotKey];
          if (val !== undefined && val !== null) {
            return json(val, 200);
          }
        } catch {
          // Fall through to legacy key check
        }
      }

      // Seamless fallback to legacy per-key blobs if present before first v2 sync
      const legacy = await store.get(`snap:${act}`);
      if (legacy) {
        return new Response(legacy, { status: 200, headers: SECURITY_HEADERS });
      }

      return json({ error: "no_router_snapshot_yet", action: act, waking: true }, 503);
    }

    // Mutating remote control actions -> queue for router & wake immediately
    if (MUTATING_ACTIONS.has(act)) {
      const params: Record<string, string> = {};
      url.searchParams.forEach((v, k) => {
        if (k !== "action" && k !== "token") params[k] = v;
      });
      const queue = await readQueue(store);
      if (queue.length < 50) {
        queue.push({
          id: crypto.randomUUID(),
          action: act,
          params,
          created_at: now,
        });
      }
      await Promise.all([
        store.set("queue:commands", JSON.stringify(queue)),
        store.set(
          "state:control",
          JSON.stringify({
            ...ctrl,
            last_client_seen: now,
            has_commands: true,
          }),
        ),
      ]);
      return json({ ok: true, queued: true, action: act });
    }

    return json({ error: "unsupported_remote_action", action: act }, 400);
  }

  return json({ error: "not_found" }, 404);
}
