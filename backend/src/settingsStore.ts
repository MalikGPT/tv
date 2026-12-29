import type { Pool } from "pg";
import { defaultSettings, settingsSchema, type Settings } from "./settings";

export async function loadSettingsWithVersion(pool: Pool, ownerId: string): Promise<{ settings: Settings; version: number }> {
  const r = await pool.query("SELECT settings_json, version FROM app_settings WHERE owner_id = $1", [ownerId]);
  if (!r.rowCount) return { settings: defaultSettings(), version: 0 };
  const parsed = settingsSchema.safeParse(JSON.parse(r.rows[0].settings_json));
  return { settings: parsed.success ? parsed.data : defaultSettings(), version: r.rows[0].version };
}
export const loadSettings = async (pool: Pool, ownerId: string) => (await loadSettingsWithVersion(pool, ownerId)).settings;

export async function saveSettings(pool: Pool, ownerId: string, patch: Partial<Settings>): Promise<Settings> {
  const merged = settingsSchema.parse({ ...(await loadSettings(pool, ownerId)), ...patch });
  await pool.query(
    `INSERT INTO app_settings (owner_id, settings_json, version) VALUES ($1,$2,1)
     ON CONFLICT (owner_id) DO UPDATE SET settings_json = EXCLUDED.settings_json, version = app_settings.version + 1, updated_at = now()`,
    [ownerId, JSON.stringify(merged)]
  );
  return merged;
}
