import { useEffect, useMemo, useState } from "react";
import { api, type Model } from "../api";
import { Badge, Card, Field, Notice, SaveBar, useSettings } from "../ui";

const STATUS_TEXT: Record<string, [string, "ok" | "error" | "info"]> = {
  connected: ["Connected to OpenRouter.", "ok"], no_key: ["No API key saved yet.", "error"], invalid_key: ["OpenRouter rejected the API key.", "error"],
  model_unavailable: ["That model is unavailable. Choose another one.", "error"], network_error: ["Could not reach OpenRouter.", "error"], openrouter_error: ["OpenRouter returned an error.", "error"],
};

export function AiSettings() {
  const { settings, setSettings, save, error, saved } = useSettings();
  const [keyInfo, setKeyInfo] = useState<{ configured: boolean; updatedAt: string | null } | null>(null);
  const [keyInput, setKeyInput] = useState(""); const [show, setShow] = useState(false); const [keyMsg, setKeyMsg] = useState("");
  const [test, setTest] = useState<{ status: string; message: string } | null>(null); const [testing, setTesting] = useState(false);
  const [models, setModels] = useState<Model[] | null>(null); const [modelErr, setModelErr] = useState(""); const [q, setQ] = useState("");

  const loadKey = () => api("/openrouter/key").then(setKeyInfo).catch(() => {});
  const loadModels = () => { setModelErr(""); api<Model[]>("/openrouter/models").then(setModels).catch((e) => setModelErr(e.message)); };
  useEffect(() => { loadKey(); loadModels(); }, []);

  const saveKey = async () => {
    setKeyMsg("");
    try { await api("/openrouter/key", { method: "POST", body: { apiKey: keyInput } }); setKeyInput(""); setShow(false); setKeyMsg("Key saved securely."); loadKey(); loadModels(); }
    catch (e) { setKeyMsg((e as Error).message); }
  };
  const removeKey = async () => { if (confirm("Remove the saved OpenRouter key? The TV assistant will stop working until you add one.")) { await api("/openrouter/key", { method: "DELETE" }); setKeyMsg("Key removed."); loadKey(); } };
  const runTest = async () => { setTesting(true); setTest(null); try { setTest(await api("/openrouter/test", { method: "POST", body: {} })); } catch (e) { setTest({ status: "network_error", message: (e as Error).message }); } finally { setTesting(false); } };

  const filtered = useMemo(() => {
    const s = q.trim().toLowerCase();
    return (models ?? []).filter((m) => !s || m.id.toLowerCase().includes(s) || m.name.toLowerCase().includes(s)).slice(0, 60);
  }, [models, q]);
  const selected = models?.find((m) => m.id === settings?.model);
  const price = (m: Model) => m.pricing?.prompt ? `$${(Number(m.pricing.prompt) * 1e6).toFixed(2)}/M in · $${(Number(m.pricing.completion ?? 0) * 1e6).toFixed(2)}/M out` : "pricing n/a";

  if (!settings) return <p className="text-white/50">{error || "Loading…"}</p>;
  return (<>
    <h1 className="text-2xl font-semibold">AI Assistant</h1>

    <Card title="OpenRouter API key" right={keyInfo?.configured ? <Badge tone="green">Saved</Badge> : <Badge tone="yellow">Not set</Badge>}>
      <p className="mb-3 text-sm text-white/50">Stored encrypted on the server. It is never shown again and never sent to your TV.</p>
      <div className="flex flex-col gap-2 sm:flex-row">
        <input className="input" type={show ? "text" : "password"} autoComplete="off" spellCheck={false} placeholder={keyInfo?.configured ? "Enter a new key to replace the saved one" : "sk-or-v1-…"} value={keyInput} onChange={(e) => setKeyInput(e.target.value)} />
        <button className="btn-ghost" onClick={() => setShow(!show)}>{show ? "Hide" : "Show"}</button>
        <button className="btn-primary" disabled={keyInput.trim().length < 10} onClick={saveKey}>{keyInfo?.configured ? "Replace" : "Save"}</button>
      </div>
      <div className="mt-3 flex flex-wrap items-center gap-2">
        <button className="btn-ghost" disabled={testing} onClick={runTest}>{testing ? "Testing…" : "Test connection"}</button>
        {keyInfo?.configured && <button className="btn-danger" onClick={removeKey}>Remove key</button>}
        {keyMsg && <span className="text-sm text-white/60">{keyMsg}</span>}
      </div>
      {test && <div className="mt-3"><Notice kind={STATUS_TEXT[test.status]?.[1] ?? "info"}>{STATUS_TEXT[test.status]?.[0] ?? test.message}{test.status !== "connected" && test.message && test.status !== "no_key" ? ` (${test.message})` : ""}</Notice></div>}
    </Card>

    <Card title="Model" right={selected ? <Badge tone="green">{selected.name}</Badge> : settings.model ? <Badge tone="yellow">{settings.model}</Badge> : <Badge tone="gray">None</Badge>}>
      {settings.model && models && !selected && <div className="mb-3"><Notice kind="error">The selected model "{settings.model}" is no longer listed by OpenRouter. Choose another one.</Notice></div>}
      <input className="input mb-3" placeholder="Search models (name or id)…" value={q} onChange={(e) => setQ(e.target.value)} />
      {modelErr && <Notice kind="error">{modelErr}</Notice>}
      {!models && !modelErr && <p className="text-sm text-white/50">Loading models…</p>}
      <ul className="max-h-96 space-y-1 overflow-y-auto pr-1">
        {filtered.map((m) => (
          <li key={m.id}>
            <button onClick={() => setSettings({ ...settings, model: m.id })} className={`w-full rounded-xl border px-3 py-2 text-left ${settings.model === m.id ? "border-[#0a84ff] bg-[#0a84ff]/15" : "border-white/10 hover:bg-white/10"}`}>
              <div className="flex flex-wrap items-center justify-between gap-1"><span className="text-sm font-medium">{m.name}</span><span className="text-xs text-white/40">{price(m)}</span></div>
              <div className="break-all text-xs text-white/40">{m.id}{m.contextLength ? ` · ${Math.round(m.contextLength / 1000)}k context` : ""}</div>
              <div className="mt-1 flex flex-wrap gap-1">{m.inputModalities.map((x) => <Badge key={x} tone="gray">{x} in</Badge>)}{m.supportedParameters.includes("tools") && <Badge tone="gray">tools</Badge>}</div>
              {m.description && <p className="mt-1 line-clamp-2 text-xs text-white/50">{m.description}</p>}
            </button>
          </li>))}
      </ul>
      {models && filtered.length === 0 && <p className="text-sm text-white/50">No models match.</p>}
      <p className="mt-2 text-xs text-white/40">Apple Assistant uses text. Models that also accept images or audio work too, but those inputs aren't used.</p>
    </Card>

    <Card title="Behavior">
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label={`Temperature (${settings.temperature})`}><input className="w-full" type="range" min={0} max={2} step={0.1} value={settings.temperature} onChange={(e) => setSettings({ ...settings, temperature: Number(e.target.value) })} /></Field>
        <Field label="Max response tokens"><input className="input" type="number" min={16} max={8192} value={settings.maxTokens} onChange={(e) => setSettings({ ...settings, maxTokens: Number(e.target.value) })} /></Field>
        <div className="sm:col-span-2"><Field label="Assistant personality (system prompt)"><textarea className="input min-h-28" maxLength={2000} value={settings.personality} onChange={(e) => setSettings({ ...settings, personality: e.target.value })} /></Field></div>
        <label className="flex items-center gap-2 text-sm sm:col-span-2"><input type="checkbox" checked={settings.historyEnabled} onChange={(e) => setSettings({ ...settings, historyEnabled: e.target.checked })} />
          Keep conversation context and history on the TV <span className="text-white/40">(the server never stores conversation text)</span></label>
      </div>
      <div className="mt-4"><SaveBar saved={saved} error={error} onSave={() => save({ model: settings.model, temperature: settings.temperature, maxTokens: settings.maxTokens, personality: settings.personality, historyEnabled: settings.historyEnabled })} /></div>
    </Card>
  </>);
}
