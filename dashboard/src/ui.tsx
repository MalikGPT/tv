import { useCallback, useEffect, useState, type ReactNode } from "react";
import { api, ApiError, type Settings } from "./api";

export const Card = ({ title, children, right }: { title?: string; children: ReactNode; right?: ReactNode }) => (
  <section className="glass p-4 sm:p-5">
    {(title || right) && <div className="mb-3 flex items-center justify-between gap-2"><h2 className="text-base font-semibold">{title}</h2>{right}</div>}
    {children}
  </section>
);

export const Field = ({ label, children, hint }: { label: string; children: ReactNode; hint?: string }) => (
  <div><span className="label">{label}</span>{children}{hint && <p className="mt-1 text-xs text-white/40">{hint}</p>}</div>
);

export function Notice({ kind, children }: { kind: "ok" | "error" | "info"; children: ReactNode }) {
  const c = kind === "ok" ? "bg-emerald-500/15 text-emerald-300" : kind === "error" ? "bg-red-500/15 text-red-300" : "bg-white/10 text-white/70";
  return <div className={`rounded-xl px-3 py-2 text-sm ${c}`}>{children}</div>;
}

export function Badge({ tone, children }: { tone: "green" | "red" | "gray" | "yellow"; children: ReactNode }) {
  const c = { green: "bg-emerald-500/20 text-emerald-300", red: "bg-red-500/20 text-red-300", gray: "bg-white/10 text-white/60", yellow: "bg-amber-500/20 text-amber-300" }[tone];
  return <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${c}`}>{children}</span>;
}

export const ago = (iso: string | null) => {
  if (!iso) return "never";
  const s = Math.max(0, (Date.now() - new Date(iso).getTime()) / 1000);
  if (s < 60) return "just now";
  if (s < 3600) return `${Math.floor(s / 60)} min ago`;
  if (s < 86400) return `${Math.floor(s / 3600)} h ago`;
  return new Date(iso).toLocaleDateString();
};

export function useSettings() {
  const [settings, setSettings] = useState<Settings | null>(null);
  const [error, setError] = useState("");
  const [saved, setSaved] = useState(false);
  const load = useCallback(() => api<Settings>("/openrouter/settings").then(setSettings).catch((e: ApiError) => setError(e.message)), []);
  useEffect(() => { load(); }, [load]);
  const save = async (patch: Partial<Settings>) => {
    setError(""); setSaved(false);
    try { setSettings(await api<Settings>("/openrouter/settings", { method: "PUT", body: patch })); setSaved(true); setTimeout(() => setSaved(false), 2500); }
    catch (e) { setError((e as Error).message); }
  };
  return { settings, setSettings, save, error, saved, reload: load };
}

export const SaveBar = ({ onSave, saved, error }: { onSave: () => void; saved: boolean; error: string }) => (
  <div className="flex flex-wrap items-center gap-3">
    <button className="btn-primary" onClick={onSave}>Save changes</button>
    {saved && <span className="text-sm text-emerald-300">Saved. The TV picks this up on its next sync.</span>}
    {error && <span className="text-sm text-red-300">{error}</span>}
  </div>
);
