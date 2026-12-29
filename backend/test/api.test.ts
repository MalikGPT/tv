import { beforeAll, beforeEach, afterEach, describe, expect, it, vi } from "vitest";
import request from "supertest";
import { newDb } from "pg-mem";
import crypto from "node:crypto";
import path from "node:path";
import { createApp } from "../src/app";
import { runMigrations } from "../src/db";

const config = {
  port: 0, databaseUrl: "x", encryptionKey: crypto.randomBytes(32), secureCookies: false,
  allowedOrigin: null, sessionTtlHours: 24, staticDir: null,
};
const SECRET_KEY = "sk-or-v1-supersecretkey-1234567890";
const PW = "correct horse battery";

let pool: any; let app: any;
const realFetch = globalThis.fetch;

async function ownerAgent() {
  const agent = request.agent(app);
  await agent.post("/api/auth/register").send({ email: "me@example.com", password: PW }).expect(201);
  return agent;
}
async function pairDevice(agent: any) {
  const p = await request(app).post("/api/devices/pair").send({ deviceName: "Living Room" }).expect(201);
  await agent.post("/api/devices/approve").send({ code: p.body.code }).expect(200);
  const c = await request(app).get(`/api/devices/pair/${p.body.pairingId}`).set("x-poll-secret", p.body.pollSecret).expect(200);
  return { token: c.body.deviceToken as string, deviceId: c.body.deviceId as string, pairing: p.body };
}

beforeAll(() => { /* pool is created per test */ });
beforeEach(async () => {
  const db = newDb();
  const { Pool } = db.adapters.createPg();
  pool = new Pool();
  await runMigrations(pool, path.join(__dirname, "..", "migrations"));
  app = createApp(pool, config, { rateLimits: false });
});
afterEach(() => { globalThis.fetch = realFetch; });

describe("auth", () => {
  it("registers only once, logs in, rejects bad password", async () => {
    expect((await request(app).get("/api/auth/status")).body.setupRequired).toBe(true);
    await ownerAgent();
    await request(app).post("/api/auth/register").send({ email: "evil@example.com", password: PW }).expect(403);
    await request(app).post("/api/auth/login").send({ email: "me@example.com", password: "wrong-password" }).expect(401);
    await request(app).post("/api/auth/login").send({ email: "me@example.com", password: PW }).expect(200);
  });
  it("stores an argon2id hash, protects owner routes, logout kills session", async () => {
    const a = await ownerAgent();
    const row = await pool.query("SELECT password_hash FROM owners");
    expect(row.rows[0].password_hash.startsWith("$argon2id$")).toBe(true);
    await request(app).get("/api/devices").expect(401);
    await a.get("/api/auth/me").expect(200);
    await a.post("/api/auth/logout").expect(200);
    await a.get("/api/auth/me").expect(401);
  });
  it("password change requires current password", async () => {
    const a = await ownerAgent();
    await a.post("/api/auth/password").send({ currentPassword: "nope", newPassword: "another long password" }).expect(403);
    await a.post("/api/auth/password").send({ currentPassword: PW, newPassword: "another long password" }).expect(200);
    await request(app).post("/api/auth/login").send({ email: "me@example.com", password: "another long password" }).expect(200);
  });
});

describe("device pairing and boundaries", () => {
  it("pairs once; code and token are single-use", async () => {
    const a = await ownerAgent();
    const p = await request(app).post("/api/devices/pair").send({ deviceName: "TV" }).expect(201);
    expect(p.body.code).toMatch(/^[A-Z2-9]{8}$/);
    await request(app).get(`/api/devices/pair/${p.body.pairingId}`).set("x-poll-secret", p.body.pollSecret).expect(200).then((r) => expect(r.body.status).toBe("waiting"));
    await request(app).get(`/api/devices/pair/${p.body.pairingId}`).set("x-poll-secret", "wrong").expect(404);
    await a.post("/api/devices/approve").send({ code: "ZZZZZZZZ" }).expect(404);
    await a.post("/api/devices/approve").send({ code: p.body.code }).expect(200);
    await a.post("/api/devices/approve").send({ code: p.body.code }).expect(404); // single use
    const c1 = await request(app).get(`/api/devices/pair/${p.body.pairingId}`).set("x-poll-secret", p.body.pollSecret).expect(200);
    expect(c1.body.deviceToken).toBeTruthy();
    await request(app).get(`/api/devices/pair/${p.body.pairingId}`).set("x-poll-secret", p.body.pollSecret).expect(410); // token only once
    const stored = await pool.query("SELECT token_hash FROM devices");
    expect(stored.rows[0].token_hash).not.toBe(c1.body.deviceToken);
  });
  it("expired codes cannot be approved", async () => {
    const a = await ownerAgent();
    const p = await request(app).post("/api/devices/pair").send({}).expect(201);
    await pool.query("UPDATE pairings SET expires_at = now() - interval '1 minute'");
    await a.post("/api/devices/approve").send({ code: p.body.code }).expect(404);
  });
  it("device token cannot reach owner routes; owner cookie cannot reach device routes", async () => {
    const a = await ownerAgent();
    const { token } = await pairDevice(a);
    for (const [m, u] of [["get", "/api/devices"], ["get", "/api/auth/me"]] as const)
      await (request(app) as any)[m](u).set("Authorization", `Bearer ${token}`).send({}).expect(401);
    await a.get("/api/tv/config").expect(401);
    await request(app).get("/api/tv/config").expect(401);
  });
  it("revoking a device blocks further access", async () => {
    const a = await ownerAgent();
    const { token, deviceId } = await pairDevice(a);
    await request(app).get("/api/tv/config").set("Authorization", `Bearer ${token}`).expect(200);
    await a.post(`/api/devices/${deviceId}/revoke`).expect(200);
    await request(app).get("/api/tv/config").set("Authorization", `Bearer ${token}`).expect(401);
  });
});

describe("tv config and sync", () => {
  it("sync stores device info and installed voices", async () => {
    const a = await ownerAgent();
    const { token } = await pairDevice(a);
    await request(app).post("/api/tv/sync").set("Authorization", `Bearer ${token}`).send({ appVersion: "1.0.0", installedVoices: [{ id: "v1", language: "en-US" }] }).expect(200);
    const list = await a.get("/api/devices").expect(200);
    expect(list.body[0].info.installedVoices[0].id).toBe("v1");
  });
});
