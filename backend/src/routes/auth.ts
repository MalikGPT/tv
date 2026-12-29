import { Router } from "express";
import type { Pool } from "pg";
import argon2 from "argon2";
import { z } from "zod";
import type { Config } from "../config";
import { randomToken, sha256, uuid } from "../crypto";
import { requireOwner, SESSION_COOKIE } from "../middleware";
import { defaultSettings } from "../settings";

const creds = z.object({ email: z.string().email().max(200).transform((s) => s.toLowerCase()), password: z.string().min(10).max(200) });
const ARGON = { type: argon2.argon2id, memoryCost: 19456, timeCost: 2, parallelism: 1 } as const;
let dummyHash: Promise<string> | null = null;

export function authRoutes(pool: Pool, config: Config, limiters: { login: any }) {
  const r = Router();
  const owner = requireOwner(pool);

  async function startSession(ownerId: string, req: any, res: any) {
    const token = randomToken(32);
    await pool.query("INSERT INTO sessions (id, owner_id, token_hash, user_agent, expires_at) VALUES ($1,$2,$3,$4, now() + ($5 || ' hours')::interval)", [
      uuid(), ownerId, sha256(token), String(req.headers["user-agent"] ?? "").slice(0, 200), String(config.sessionTtlHours),
    ]);
    res.cookie(SESSION_COOKIE, token, {
      httpOnly: true, sameSite: "strict", secure: config.secureCookies, maxAge: config.sessionTtlHours * 3600_000, path: "/",
    });
  }

  r.get("/status", async (_req, res) => {
    const c = await pool.query("SELECT count(*)::int AS n FROM owners");
    res.json({ setupRequired: c.rows[0].n === 0 });
  });

  // Initial owner setup only: refuses once an owner exists.
  r.post("/register", limiters.login, async (req, res) => {
    const body = creds.safeParse(req.body);
    if (!body.success) return res.status(400).json({ error: "Valid email and a password of at least 10 characters are required" });
    const existing = await pool.query("SELECT count(*)::int AS n FROM owners");
    if (existing.rows[0].n > 0) return res.status(403).json({ error: "An owner account already exists" });
    const id = uuid();
    await pool.query("INSERT INTO owners (id, email, password_hash) VALUES ($1,$2,$3)", [id, body.data.email, await argon2.hash(body.data.password, ARGON)]);
    await pool.query("INSERT INTO app_settings (owner_id, settings_json) VALUES ($1,$2)", [id, JSON.stringify(defaultSettings())]);
    await startSession(id, req, res);
    res.status(201).json({ email: body.data.email });
  });

  r.post("/login", limiters.login, async (req, res) => {
    const body = creds.pick({ email: true }).extend({ password: z.string().min(1).max(200) }).safeParse(req.body);
    if (!body.success) return res.status(400).json({ error: "Email and password required" });
    const u = await pool.query("SELECT id, password_hash FROM owners WHERE email = $1", [body.data.email]);
    let ok = false;
    if (u.rowCount) ok = await argon2.verify(u.rows[0].password_hash, body.data.password).catch(() => false);
    else { dummyHash ??= argon2.hash("dummy-password", ARGON); await argon2.verify(await dummyHash, body.data.password).catch(() => false); }
    if (!ok) return res.status(401).json({ error: "Incorrect email or password" });
    await startSession(u.rows[0].id, req, res);
    res.json({ ok: true });
  });

  r.post("/logout", owner, async (req, res) => {
    await pool.query("DELETE FROM sessions WHERE id = $1", [req.sessionId]);
    res.clearCookie(SESSION_COOKIE, { path: "/" });
    res.json({ ok: true });
  });

  r.get("/me", owner, async (req, res) => {
    const u = await pool.query("SELECT email, created_at FROM owners WHERE id = $1", [req.ownerId]);
    res.json({ email: u.rows[0].email, createdAt: u.rows[0].created_at });
  });

  r.post("/password", owner, async (req, res) => {
    const body = z.object({ currentPassword: z.string().max(200), newPassword: z.string().min(10).max(200) }).safeParse(req.body);
    if (!body.success) return res.status(400).json({ error: "New password must be at least 10 characters" });
    const u = await pool.query("SELECT password_hash FROM owners WHERE id = $1", [req.ownerId]);
    if (!(await argon2.verify(u.rows[0].password_hash, body.data.currentPassword).catch(() => false)))
      return res.status(403).json({ error: "Current password is incorrect" });
    await pool.query("UPDATE owners SET password_hash = $1 WHERE id = $2", [await argon2.hash(body.data.newPassword, ARGON), req.ownerId]);
    await pool.query("DELETE FROM sessions WHERE owner_id = $1 AND id <> $2", [req.ownerId, req.sessionId]);
    res.json({ ok: true });
  });

  r.get("/sessions", owner, async (req, res) => {
    const s = await pool.query("SELECT id, user_agent, created_at, expires_at FROM sessions WHERE owner_id = $1 AND expires_at > now() ORDER BY created_at DESC", [req.ownerId]);
    res.json(s.rows.map((x) => ({ id: x.id, userAgent: x.user_agent, createdAt: x.created_at, expiresAt: x.expires_at, current: x.id === req.sessionId })));
  });

  r.delete("/sessions/:id", owner, async (req, res) => {
    await pool.query("DELETE FROM sessions WHERE id = $1 AND owner_id = $2", [req.params.id, req.ownerId]);
    res.json({ ok: true });
  });

  return r;
}
