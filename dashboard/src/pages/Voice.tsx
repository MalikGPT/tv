import { useEffect, useState } from "react";
import { api, type Device } from "../api";
import { Badge, Card, Field, Notice, SaveBar, useSettings } from "../ui";

export function Voice() {
  const { settings, setSettings, save, error, saved } = useSettings();
  const [devices, setDevices] = useState<Device[]>([]);
  useEffect(() => { api<Device[]>("/devices").then(setDevices).catch(() => {}); }, []);
  if (!settings) return <p className="text-white/50">{error || "Loading…"}</p>;
  const voices: { id: string; name?: string; language?: string }[] = devices.flatMap((d) => d.info.installedVoices ?? []);
  const unique = [...new Map(voices.map((v) => [v.id, v])).values()].sort((a, b) => (a.language ?? "").localeCompare(b.language ?? ""));
  const missing = settings.voiceId && unique.length > 0 && !unique.some((v) => v.id === settings.voiceId);
  return (<>
    <h1 className="text-2xl font-semibold">Voice</h1>
    <Card title="Spoken responses">
      <label className="mb-4 flex items-center gap-2 text-sm"><input type="checkbox" checked={settings.voiceEnabled} onChange={(e) => setSettings({ ...settings, voiceEnabled: e.target.checked })} /> Read answers aloud on the TV (Android TextToSpeech)</label>
      <div className="grid gap-4 sm:grid-cols-2">
        <div className="sm:col-span-2"><Field label="Preferred voice" hint="Voices come from what's installed on your TV. Open the TV app once so it can report them. If the voice isn't installed, the TV falls back to its default voice.">
          <select className="input" value={settings.voiceId} onChange={(e) => setSettings({ ...settings, voiceId: e.target.value })}>
            <option value="">TV default voice</option>
            {unique.map((v) => <option key={v.id} value={v.id}>{v.name ?? v.id} {v.language ? `(${v.language})` : ""}</option>)}
            {settings.voiceId && !unique.some((v) => v.id === settings.voiceId) && <option value={settings.voiceId}>{settings.voiceId} (not reported)</option>}
          </select></Field></div>
        {missing && <div className="sm:col-span-2"><Notice kind="error">This voice isn't reported as installed on any paired TV. It will fall back to the default voice.</Notice></div>}
        {unique.length === 0 && <div className="sm:col-span-2"><Notice kind="info">No voice list yet. Once a TV syncs, its installed voices appear here. <Badge tone="gray">{devices.length} device(s)</Badge></Notice></div>}
        <Field label="Language (optional)" hint="Locale like en-US. Empty uses the voice's own language."><input className="input" maxLength={20} value={settings.language} onChange={(e) => setSettings({ ...settings, language: e.target.value })} placeholder="en-US" /></Field>
        <span />
        <Field label={`Speech speed (${settings.speechRate.toFixed(2)}×)`}><input className="w-full" type="range" min={0.5} max={2} step={0.05} value={settings.speechRate} onChange={(e) => setSettings({ ...settings, speechRate: Number(e.target.value) })} /></Field>
        <Field label={`Pitch (${settings.pitch.toFixed(2)})`}><input className="w-full" type="range" min={0.5} max={1.5} step={0.05} value={settings.pitch} onChange={(e) => setSettings({ ...settings, pitch: Number(e.target.value) })} /></Field>
      </div>
      <p className="mt-3 text-xs text-white/40">Use "Test voice" in the TV app's Assistant settings to preview a voice.</p>
      <div className="mt-4"><SaveBar saved={saved} error={error} onSave={() => save({ voiceEnabled: settings.voiceEnabled, voiceId: settings.voiceId, language: settings.language, speechRate: settings.speechRate, pitch: settings.pitch })} /></div>
    </Card>
  </>);
}
