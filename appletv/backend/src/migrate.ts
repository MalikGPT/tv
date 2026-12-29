import { Pool } from "pg";
import { runMigrations } from "./db";

const url = process.env.DATABASE_URL;
if (!url) throw new Error("DATABASE_URL is required");
const pool = new Pool({ connectionString: url, ssl: url.includes("localhost") ? false : { rejectUnauthorized: false } });
runMigrations(pool).then(() => pool.end()).catch((e) => { console.error(e); process.exit(1); });
