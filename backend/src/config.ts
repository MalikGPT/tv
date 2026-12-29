import crypto from "node:crypto";
export interface Config {
  port: number;
  databaseUrl: string;
  encryptionKey: Buffer; // 32 bytes, derived via SHA-256 of ENCRYPTION_KEY
  secureCookies: boolean;
  allowedOrigin: string | null;
  sessionTtlHours: number;
  staticDir: string | null;
}

export function loadConfig(env: NodeJS.ProcessEnv = process.env): Config {
  const raw = env.ENCRYPTION_KEY;
  if (!raw || raw.length < 32) throw new Error("ENCRYPTION_KEY is required and must be at least 32 characters of random data");
  // Derive the 32-byte AES-256 key from the secret, so any sufficiently long random string works.
  const encryptionKey = crypto.createHash("sha256").update(raw).digest();
  if (!env.DATABASE_URL) throw new Error("DATABASE_URL is required");
  return {
    port: Number(env.PORT ?? 3000),
    databaseUrl: env.DATABASE_URL,
    encryptionKey,
    secureCookies: env.NODE_ENV === "production",
    allowedOrigin: env.ALLOWED_ORIGIN || null,
    sessionTtlHours: Number(env.SESSION_TTL_HOURS ?? 24 * 7),
    staticDir: env.DASHBOARD_DIST || null,
  };
}
