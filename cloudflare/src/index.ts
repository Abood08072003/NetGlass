/**
 * NetGlass Cloudflare Worker Relay — Remote Access for ANY OpenWrt Router
 *
 * Works even behind CGNAT and on tiny 16MB NOR-flash routers that cannot run cloudflared.
 * - Router pushes encrypted snapshots via POST /api/sync and pulls queued commands.
 * - NetGlass Android / Web clients read /cgi-bin/netglass?action=... using the exact same API contract!
 * - Protected by a Wrangler Secret (`NETGLASS_SECRET`) compared with timingSafeEqual.
 */

export interface Env {
  NETGLASS_KV?: KVNamespace;
  NETGLASS_SECRET?: string;
}

interface QueuedCommand {
  id: string;
  action: string;
  params: Record<string, string>;
  created_at: number;
}

const SECURITY_HEADERS: Record<string, string> = {
  "Content-Type": "application/json; charset=utf-8",
  "Cache-Control": "no-store",
  "X-Content-Type-Options": "nosniff",
  "X-Frame-Options": "DENY",
  "Referrer-Policy": "no-referrer",
  "Cross-Origin-Resource-Policy": "same-origin",
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: SECURITY_HEADERS });
}

async function verifySecret(request: Request, secret: string): Promise<boolean> {
  if (!secret || secret.length < 8) return false;
  const headerTok =
    request.headers.get("X-NetGlass-Token") ||
    (request.headers.get("Authorization") || "").replace(/^Bearer\s+/i, "").trim();
  if (!headerTok) return false;

  const enc = new TextEncoder();
  const a = enc.encode(headerTok);
  const b = enc.encode(secret);
  if (a.byteLength !== b.byteLength) return false;

  // Constant-time comparison via Web Crypto API
  const subtle = crypto.subtle as SubtleCrypto & {
    timingSafeEqual?: (a: BufferSource, b: BufferSource) => boolean;
  };
  if (typeof subtle.timingSafeEqual === "function") {
    return subtle.timingSafeEqual(a, b);
  }
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
  return diff === 0;
}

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

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);

    if (url.pathname === "/health") {
      return json({
        ok: true,
        service: "netglass-cloud-relay",
        kv_bound: Boolean(env.NETGLASS_KV),
        secret_set: Boolean(env.NETGLASS_SECRET && env.NETGLASS_SECRET.length >= 8),
      });
    }

    if (!(await verifySecret(request, env.NETGLASS_SECRET || ""))) {
      return json({ error: "unauthorized", auth_required: true }, 401);
    }

    if (!env.NETGLASS_KV) {
      return json(
        { error: "kv_not_bound", hint: "Bind a KV namespace named NETGLASS_KV in Cloudflare Settings -> Bindings" },
        503,
      );
    }

    // 1. Router heartbeat: push latest state + return pending remote commands
    if (url.pathname === "/api/sync" && request.method === "POST") {
      const len = Number(request.headers.get("content-length") || "0");
      if (len > 512_000) return json({ error: "payload_too_large" }, 413);

      let payload: Record<string, unknown>;
      try {
        payload = (await request.json()) as Record<string, unknown>;
      } catch {
        return json({ error: "invalid_json" }, 400);
      }

      const now = Math.floor(Date.now() / 1000);
      const writes: Promise<void>[] = [];
      for (const key of ["summary", "live", "rules", "ping", "alerts"] as const) {
        if (payload[key] !== undefined) {
          writes.push(
            env.NETGLASS_KV.put(`snap:${key}`, JSON.stringify(payload[key]), {
              expirationTtl: 86400,
            }),
          );
        }
      }
      writes.push(env.NETGLASS_KV.put("snap:meta", JSON.stringify({ last_sync: now }), { expirationTtl: 86400 }));
      await Promise.all(writes);

      const rawQueue = await env.NETGLASS_KV.get("queue:commands");
      const commands: QueuedCommand[] = rawQueue ? JSON.parse(rawQueue) : [];
      if (commands.length > 0) {
        await env.NETGLASS_KV.put("queue:commands", "[]", { expirationTtl: 86400 });
      }
      return json({ ok: true, ts: now, commands });
    }

    // 2. Client API (compatible with NetGlass Android & Web `/cgi-bin/netglass?action=...`)
    if (url.pathname === "/cgi-bin/netglass" || url.pathname === "/api/netglass") {
      const action = url.searchParams.get("action") || "summary";

      if (action === "summary" || action === "live" || action === "rules" || action === "ping" || action === "alerts") {
        const cached = await env.NETGLASS_KV.get(`snap:${action}`);
        if (!cached) {
          return json({ error: "no_router_snapshot_yet", action }, 503);
        }
        return new Response(cached, { status: 200, headers: SECURITY_HEADERS });
      }

      if (MUTATING_ACTIONS.has(action)) {
        const params: Record<string, string> = {};
        url.searchParams.forEach((v, k) => {
          if (k !== "action" && k !== "token") params[k] = v;
        });
        const rawQueue = await env.NETGLASS_KV.get("queue:commands");
        const queue: QueuedCommand[] = rawQueue ? JSON.parse(rawQueue) : [];
        if (queue.length < 50) {
          queue.push({
            id: crypto.randomUUID(),
            action,
            params,
            created_at: Math.floor(Date.now() / 1000),
          });
          await env.NETGLASS_KV.put("queue:commands", JSON.stringify(queue), { expirationTtl: 3600 });
        }
        return json({ ok: true, queued: true, action });
      }

      return json({ error: "unsupported_remote_action", action }, 400);
    }

    return json({ error: "not_found" }, 404);
  },
};
