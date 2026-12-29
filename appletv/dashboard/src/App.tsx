import { useEffect, useState } from "react";
import { api } from "./api";
import { AuthScreen } from "./pages/Auth";
import { Overview } from "./pages/Overview";
import { AiSettings } from "./pages/AiSettings";
import { Devices } from "./pages/Devices";
import { Appearance } from "./pages/Appearance";
import { Voice } from "./pages/Voice";
import { System } from "./pages/System";
import { Account } from "./pages/Account";

const PAGES = [
  ["overview", "Overview", Overview], ["ai", "AI Assistant", AiSettings], ["devices", "Devices", Devices],
  ["appearance", "Appearance", Appearance], ["voice", "Voice", Voice], ["system", "System", System], ["account", "Account", Account],
] as const;

export default function App() {
  const [me, setMe] = useState<{ email: string } | null | undefined>(undefined);
  const [setupRequired, setSetupRequired] = useState(false);
  const [page, setPage] = useState<string>(() => location.hash.slice(1) || "overview");

  const refresh = async () => {
    try { setMe(await api("/auth/me")); }
    catch {
      setMe(null);
      api<{ setupRequired: boolean }>("/auth/status").then((s) => setSetupRequired(s.setupRequired)).catch(() => {});
    }
  };
  useEffect(() => { refresh(); }, []);
  useEffect(() => { const h = () => setPage(location.hash.slice(1) || "overview"); addEventListener("hashchange", h); return () => removeEventListener("hashchange", h); }, []);

  if (me === undefined) return <div className="grid min-h-screen place-items-center text-white/60">Loading…</div>;
  if (me === null) return <AuthScreen setupRequired={setupRequired} onDone={refresh} />;

  const Current = (PAGES.find((p) => p[0] === page) ?? PAGES[0])[2];
  return (
    <div className="mx-auto flex min-h-screen max-w-6xl flex-col gap-4 p-3 pb-24 sm:p-6 md:flex-row">
      <nav className="glass hidden h-fit w-56 shrink-0 flex-col gap-1 p-3 md:flex">
        <div className="px-3 pb-3 pt-2 text-sm font-semibold">Apple TV Control Center</div>
        {PAGES.map(([id, label]) => (
          <a key={id} href={`#${id}`} className={`rounded-xl px-3 py-2 text-sm ${page === id ? "bg-white/15" : "hover:bg-white/10 text-white/70"}`}>{label}</a>
        ))}
      </nav>
      <main className="flex-1 space-y-4"><Current onSignedOut={refresh} email={me.email} /></main>
      <nav className="glass fixed inset-x-3 bottom-3 flex justify-between overflow-x-auto p-1.5 md:hidden" style={{ paddingBottom: "max(0.375rem, env(safe-area-inset-bottom))" }}>
        {PAGES.map(([id, label]) => (
          <a key={id} href={`#${id}`} className={`shrink-0 rounded-xl px-3 py-2 text-xs ${page === id ? "bg-white/15" : "text-white/60"}`}>{label.split(" ")[0]}</a>
        ))}
      </nav>
    </div>
  );
}
