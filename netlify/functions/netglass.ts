import type { Context } from "@netlify/functions";
import { getStore } from "@netlify/blobs";
import crypto from "node:crypto";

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

const MUTATING_ACTIONS = new Set([
  "save_rule",
  "toggle_rule",
  "delete_rule",
  "kick",
  "rename",
  "merge",
  "unmerge",
  "alerts_read",
  "alerts_clear",
  "flush",
]);

export default async function handler(request: Request, _context: Context): Promise<Response> {
  const url = new URL(request.url);
  const path = url.pathname;
  const secret = (process.env.NETGLASS_SECRET || "").trim();

  // Health check works on /health (or direct GET with no action)
  if (path === "/health" || (request.method === "GET" && !url.searchParams.has("action") && path.includes("netglass") && !path.startsWith("/cgi-bin"))) {
    return json({
      ok: true,
      service: "netglass-netlify-relay",
      storage: "netlify-blobs",
      secret_set: secret.length >= 8,
    });
  }

  if (!verifySecret(request, secret)) {
    return json({ error: "unauthorized", auth_required: true }, 401);
  }

  const store = getStore("netglass-relay");

  // 1. Router heartbeat: push latest snapshots + fetch pending remote commands
  if (request.method === "POST" && (path === "/api/sync" || path.endsWith("/netglass"))) {
    const len = Number(request.headers.get("content-length") || "0");
    if (len > 512_000) return json({ error: "payload_too_large" }, 413);

    let payload: Record<string, unknown>;
    try {
      payload = (await request.json()) as Record<string, unknown>;
    } catch {
      return json({ error: "invalid_json" }, 400);
    }

    const now = Math.floor(Date.now() / 1000);
    const writes: Promise<unknown>[] = [];
    for (const key of ["summary", "live", "rules", "ping", "alerts"] as const) {
      if (payload[key] !== undefined) {
        writes.push(store.set(`snap:${key}`, JSON.stringify(payload[key])));
      }
    }
    writes.push(store.set("snap:meta", JSON.stringify({ last_sync: now })));
    await Promise.all(writes);

    const rawQueue = await store.get("queue:commands");
    const commands: QueuedCommand[] = rawQueue ? JSON.parse(rawQueue) : [];
    if (commands.length > 0) {
      await store.set("queue:commands", "[]");
    }
    return json({ ok: true, ts: now, commands });
  }

  // 2. Client API (100% compatible with NetGlass Android & Web `/cgi-bin/netglass?action=...`)
  if (path === "/cgi-bin/netglass" || path === "/api/netglass" || url.searchParams.has("action")) {
    const action = url.searchParams.get("action") || "summary";

    if (action === "summary" || action === "live" || action === "rules" || action === "ping" || action === "alerts") {
      const cached = await store.get(`snap:${action}`);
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
      const rawQueue = await store.get("queue:commands");
      const queue: QueuedCommand[] = rawQueue ? JSON.parse(rawQueue) : [];
      if (queue.length < 50) {
        queue.push({
          id: crypto.randomUUID(),
          action,
          params,
          created_at: Math.floor(Date.now() / 1000),
        });
        await store.set("queue:commands", JSON.stringify(queue));
      }
      return json({ ok: true, queued: true, action });
    }

    return json({ error: "unsupported_remote_action", action }, 400);
  }

  return json({ error: "not_found" }, 404);
}
