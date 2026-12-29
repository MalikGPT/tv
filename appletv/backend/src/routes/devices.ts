import { Router } from "express";
import type { Pool } from "pg";
import { z } from "zod";
import { normalizeCode, pairingCode, randomToken, sha256, uuid } from "../crypto";
import { requireOwner } from "../middleware";

const PAIR_TTL_MIN = 10;
const MAX_OPEN_PAIRINGS = 25;

export function deviceRoutes(pool: Pool, limiters: { pair: any; approve: any }) {
  const r = Router();
  const owner = requireOwner(pool);

  // --- Called by the TV (unauthenticated, strictly rate-limited) ---
  r.post("/pair", limiters.pair, async (req, res) => {
    const body = z.object({
      deviceName: z.string().trim().min(1).max(60).default("Fire TV"),
      appVersion: z.string().max(40).optional(),
      deviceModel: z.string().max(80).optional(),
    }).safeParse(req.body ?? {});
    if (!body.success) return res.status(400).json({ error: "Invalid request" });
    await pool.query("DELETE FROM pairings WHERE expires_at < now() - interval '1 hour'");
    const open = await pool.query("SELECT count(*)::int AS n FROM pairings WHERE status = 'waiting' AND expires_at > now()");
    if (open.rows[0].n >= MAX_OPEN_PAIRINGS) return res.status(429).json({ error: "Too many pairing requests, try again shortly" });

    const id = uuid();
    const pollSecret = randomToken(24);
    let code = "";
    for (let i = 0; i < 5; i++) {
      code = pairingCode();
      try {
        await pool.query(
          "INSERT INTO pairings (id, code_hash, poll_secret_hash, device_name, info_json, expires_at) VALUES ($1,$2,$3,$4,$5, now() + ($6 || ' minutes')::interval)",
          [id, sha256(code), sha256(pollSecret), body.data.deviceName, JSON.stringify({ appVersion: body.data.appVersion, deviceModel: body.data.deviceModel }), String(PAIR_TTL_MIN)]
        );
        break;
      } catch (e) { if (i === 4) throw e; }
    }
    res.status(201).json({ pairingId: id, pollSecret, code, expiresInSeconds: PAIR_TTL_MIN * 60 });
  });

  // TV polls until the owner approves. The device token is returned exactly once.
  r.get("/pair/:id", limiters.pair, async (req, res) => {
    const secret = String(req.headers["x-poll-secret"] ?? "");
    const p = await pool.query("SELECT * FROM pairings WHERE id = $1", [req.params.id]);
    if (!p.rowCount || sha256(secret) !== p.rows[0].poll_secret_hash) return res.status(404).json({ error: "Unknown pairing" });
    const row = p.rows[0];
    if (row.status === "claimed") return res.status(410).json({ status: "claimed" });
    if (new Date(row.expires_at) < new Date() && row.status === "waiting") return res.status(410).json({ status: "expired" });
    if (row.status === "waiting") return res.json({ status: "waiting" });
    // approved -> mint token once
    const token = randomToken(32);
    const upd = await pool.query("UPDATE pairings SET status = 'claimed' WHERE id = $1 AND status = 'approved'", [row.id]);
    if (!upd.rowCount) return res.status(410).json({ status: "claimed" });
    await pool.query("UPDATE devices SET token_hash = $1, status = 'active', last_seen = now() WHERE id = $2", [sha256(token), row.device_id]);
    res.json({ status: "approved", deviceToken: token, deviceId: row.device_id });
  });

  // --- Owner-only ---
  r.post("/approve", owner, limiters.approve, async (req, res) => {
    const body = z.object({ code: z.string().min(4).max(20), name: z.string().trim().min(1).max(60).optional() }).safeParse(req.body);
    if (!body.success) return res.status(400).json({ error: "Enter the pairing code shown on your TV" });
    const p = await pool.query("SELECT * FROM pairings WHERE code_hash = $1", [sha256(normalizeCode(body.data.code))]);
    const row = p.rows[0];
    if (!row || row.status !== "waiting" || new Date(row.expires_at) < new Date())
      return res.status(404).json({ error: "Code is invalid or expired" });
    const deviceId = uuid();
    await pool.query("INSERT INTO devices (id, owner_id, name, status, info_json) VALUES ($1,$2,$3,'pending',$4)", [deviceId, req.ownerId, body.data.name ?? row.device_name, row.info_json]);
    const upd = await pool.query("UPDATE pairings SET status = 'approved', owner_id = $1, device_id = $2 WHERE id = $3 AND status = 'waiting'", [req.ownerId, deviceId, row.id]);
    if (!upd.rowCount) return res.status(404).json({ error: "Code is invalid or expired" });
    res.json({ deviceId, name: body.data.name ?? row.device_name });
  });

  const present = (d: any) => ({
    id: d.id, name: d.name, status: d.status, lastSeen: d.last_seen, createdAt: d.created_at, revokedAt: d.revoked_at, info: JSON.parse(d.info_json || "{}"),
  });

  r.get("/", owner, async (req, res) => {
    const d = await pool.query("SELECT * FROM devices WHERE owner_id = $1 ORDER BY created_at DESC", [req.ownerId]);
    res.json(d.rows.map(present));
  });

  r.patch("/:id", owner, async (req, res) => {
    const body = z.object({ name: z.string().trim().min(1).max(60) }).safeParse(req.body);
    if (!body.success) return res.status(400).json({ error: "Name required" });
    const u = await pool.query("UPDATE devices SET name = $1 WHERE id = $2 AND owner_id = $3", [body.data.name, req.params.id, req.ownerId]);
    if (!u.rowCount) return res.status(404).json({ error: "Device not found" });
    res.json({ ok: true });
  });

  r.post("/:id/revoke", owner, async (req, res) => {
    const u = await pool.query("UPDATE devices SET status = 'revoked', token_hash = NULL, revoked_at = now() WHERE id = $1 AND owner_id = $2", [req.params.id, req.ownerId]);
    if (!u.rowCount) return res.status(404).json({ error: "Device not found" });
    res.json({ ok: true });
  });

  r.delete("/:id", owner, async (req, res) => {
    const u = await pool.query("DELETE FROM devices WHERE id = $1 AND owner_id = $2", [req.params.id, req.ownerId]);
    if (!u.rowCount) return res.status(404).json({ error: "Device not found" });
    res.json({ ok: true });
  });

  return r;
}
