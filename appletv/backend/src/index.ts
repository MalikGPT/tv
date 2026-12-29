import { Pool } from "pg";
import { loadConfig } from "./config";
import { runMigrations } from "./db";
import { createApp } from "./app";

async function main() {
  const config = loadConfig();
  const pool = new Pool({
    connectionString: config.databaseUrl,
    ssl: /localhost|127\.0\.0\.1/.test(config.databaseUrl) ? false : { rejectUnauthorized: false },
  });
  await runMigrations(pool);
  createApp(pool, config).listen(config.port, () => console.log(`backend listening on ${config.port}`));
}
main().catch((e) => { console.error(e); process.exit(1); });
