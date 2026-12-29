import { Router } from "express";
import type { Pool } from "pg";
import { z } from "zod";
import { requireDevice } from "../middleware";
import { loadSettingsWithVersion } from "../settingsStore";

const syncBody = z.object({
  appVersion: z.string().max(40).optional(),
  deviceModel: z.string().max(80).optional(),
  osVersion: z.string().max(40).optional(),
  installedVoices: z.array(z.object({ id: z.string().max(200), name: z.string().max(200).optional(), language: z.string().max(20).optional() })).max(500).optional(),
  voiceAvailable: z.boolean().optional(),
});

export function tvRoutes(pool: Pool) {
  const r = Router();
  r.use(requireDevice(pool));

  async function config(ownerId: string) {
    const { settings, version } = await loadSettingsWithVersion(pool, ownerId);
    const k = await pool.query("SELECT 1 FROM openrouter_credentials WHERE owner_id = $1", [ownerId]);
    return { version, settings, aiConfigured: !!k.rowCount && !!settings.model, serverTime: new Date().toISOString() };
  }

  r.get("/config", async (req, res) => res.json(await config(req.deviceOwnerId!)));

  r.post("/sync", async (req, res) => {
    const body = syncBody.safeParse(req.body ?? {});
    if (!body.success) return res.status(400).json({ error: "Invalid sync payload" });
    await pool.query("UPDATE devices SET info_json = $1, last_seen = now() WHERE id = $2", [JSON.stringify(body.data), req.deviceId]);
    res.json(await config(req.deviceOwnerId!));
  });

  return r;
}
