export class ApiError extends Error { constructor(public status: number, message: string) { super(message); } }

export async function api<T = any>(path: string, opts: { method?: string; body?: unknown } = {}): Promise<T> {
  let res: Response;
  try {
    res = await fetch(`/api${path}`, {
      method: opts.method ?? "GET",
      credentials: "same-origin",
      headers: opts.body !== undefined ? { "Content-Type": "application/json" } : undefined,
      body: opts.body !== undefined ? JSON.stringify(opts.body) : undefined,
    });
  } catch {
    throw new ApiError(0, "Cannot reach the server. If it was idle, Render may be waking it up; try again in about 30 seconds.");
  }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new ApiError(res.status, data.error ?? `Request failed (${res.status})`);
  return data as T;
}

export interface Settings {
  model: string; personality: string; temperature: number; maxTokens: number; historyEnabled: boolean;
  voiceEnabled: boolean; voiceId: string; speechRate: number; pitch: number; language: string;
  theme: "light" | "dark" | "auto"; wallpaper: string; accent: string; animationIntensity: number;
}
export interface Device { id: string; name: string; status: string; lastSeen: string | null; createdAt: string; info: any }
export interface Model { id: string; name: string; description: string; contextLength: number | null; pricing: { prompt?: string; completion?: string } | null; inputModalities: string[]; outputModalities: string[]; supportedParameters: string[] }
