import fs from "node:fs";
import path from "node:path";
import type { Pool } from "pg";

export async function runMigrations(pool: Pool, dir = path.join(__dirname, "..", "migrations")) {
  await pool.query("CREATE TABLE IF NOT EXISTS schema_migrations (name TEXT PRIMARY KEY, applied_at TIMESTAMPTZ NOT NULL DEFAULT now())");
  const files = fs.readdirSync(dir).filter((f) => f.endsWith(".sql")).sort();
  for (const f of files) {
    const done = await pool.query("SELECT 1 FROM schema_migrations WHERE name = $1", [f]);
    if (done.rowCount) continue;
    await pool.query(fs.readFileSync(path.join(dir, f), "utf8"));
    await pool.query("INSERT INTO schema_migrations (name) VALUES ($1)", [f]);
    console.log(`migration applied: ${f}`);
  }
}
