import type { NextFunction, Request, Response } from "express";
import type { Pool } from "pg";
import { sha256 } from "./crypto";

declare global {
  namespace Express {
    interface Request {
      ownerId?: string;
      sessionId?: string;
      deviceId?: string;
      deviceOwnerId?: string;
    }
  }
}

export const SESSION_COOKIE = "atv_session";

// Owner-only: requires a dashboard session cookie. Device tokens never work here.
export const requireOwner = (pool: Pool) => async (req: Request, res: Response, next: NextFunction) => {
  try {
    const token = req.cookies?.[SESSION_COOKIE];
    if (!token) return res.status(401).json({ error: "Not signed in" });
    const r = await pool.query(
      "SELECT id, owner_id FROM sessions WHERE token_hash = $1 AND expires_at > now()",
      [sha256(token)]
    );
    if (!r.rowCount) return res.status(401).json({ error: "Session expired" });
    req.ownerId = r.rows[0].owner_id;
    req.sessionId = r.rows[0].id;
    next();
  } catch (e) { next(e); }
};

// Device-only: requires `Authorization: Bearer <device token>`. Cookies are ignored.
export const requireDevice = (pool: Pool) => async (req: Request, res: Response, next: NextFunction) => {
  try {
    const h = req.headers.authorization ?? "";
    const m = /^Bearer\s+(.+)$/i.exec(h);
    if (!m) return res.status(401).json({ error: "Device token required" });
    const r = await pool.query(
      "SELECT id, owner_id FROM devices WHERE token_hash = $1 AND status = 'active' AND revoked_at IS NULL",
      [sha256(m[1])]
    );
    if (!r.rowCount) return res.status(401).json({ error: "Device not authorized" });
    req.deviceId = r.rows[0].id;
    req.deviceOwnerId = r.rows[0].owner_id;
    pool.query("UPDATE devices SET last_seen = now() WHERE id = $1", [r.rows[0].id]).catch(() => {});
    next();
  } catch (e) { next(e); }
};
