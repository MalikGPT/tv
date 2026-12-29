import path from "node:path";
import fs from "node:fs";
import express from "express";
import cookieParser from "cookie-parser";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import type { Pool } from "pg";
import type { Config } from "./config";
import { authRoutes } from "./routes/auth";
import { deviceRoutes } from "./routes/devices";
import { tvRoutes } from "./routes/tv";
import { requireOwner } from "./middleware";

export function createApp(pool: Pool, config: Config, opts: { rateLimits?: boolean } = {}) {
  const app = express();
  app.set("trust proxy", 1);
  app.use(helmet({ contentSecurityPolicy: { directives: { "default-src": ["'self'"], "img-src": ["'self'", "data:"], "style-src": ["'self'", "'unsafe-inline'"] } } }));
  app.use(express.json({ limit: "100kb" }));
  app.use(cookieParser());

  if (config.allowedOrigin) {
    app.use((req, res, next) => {
      if (req.headers.origin === config.allowedOrigin) {
        res.setHeader("Access-Control-Allow-Origin", config.allowedOrigin);
        res.setHeader("Access-Control-Allow-Credentials", "true");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Poll-Secret");
        res.setHeader("Access-Control-Allow-Methods", "GET,POST,PUT,PATCH,DELETE,OPTIONS");
        res.setHeader("Vary", "Origin");
      }
      if (req.method === "OPTIONS") return res.sendStatus(204);
      next();
    });
  }

  // CSRF defense for cookie-authenticated writes: require JSON content type + same-site cookie (set in auth).
  app.use("/api", (req, res, next) => {
    if (["POST", "PUT", "PATCH", "DELETE"].includes(req.method) && req.headers["content-length"] !== "0" && req.headers["content-length"] !== undefined && !req.is("application/json"))
      return res.status(415).json({ error: "Content-Type must be application/json" });
    next();
  });

  const lim = (windowMs: number, max: number) =>
    opts.rateLimits === false ? ((_q: any, _s: any, n: any) => n()) : rateLimit({ windowMs, limit: max, standardHeaders: true, legacyHeaders: false, message: { error: "Too many requests, slow down" } });
  const limiters = {
    login: lim(15 * 60_000, 10),
    pair: lim(60_000, 20),
    approve: lim(60_000, 10),
    chat: lim(60_000, 30),
  };

  app.get("/api/health", async (_req, res) => {
    try { await pool.query("SELECT 1"); res.json({ status: "ok", time: new Date().toISOString() }); }
    catch { res.status(503).json({ status: "database_unavailable" }); }
  });

  app.use("/api/auth", authRoutes(pool, config, limiters));
  app.use("/api/devices", deviceRoutes(pool, limiters));
  app.use("/api/tv", tvRoutes(pool));

  app.use("/api", (_req, res) => res.status(404).json({ error: "Not found" }));

  if (config.staticDir && fs.existsSync(config.staticDir)) {
    app.use(express.static(config.staticDir, { index: false, maxAge: "1h" }));
    app.get("*", (_req, res) => res.sendFile(path.resolve(config.staticDir!, "index.html")));
  }

  app.use((err: any, _req: express.Request, res: express.Response, _next: express.NextFunction) => {
    console.error("request error:", err?.message ?? "unknown"); // never log bodies or keys
    res.status(500).json({ error: "Internal server error" });
  });
  return app;
}
