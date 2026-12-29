import wallpapers from "../../../shared/wallpapers.json";
import { Card, Field, SaveBar, useSettings } from "../ui";

export function Appearance() {
  const { settings, setSettings, save, error, saved } = useSettings();
  if (!settings) return <p className="text-white/50">{error || "Loading…"}</p>;
  return (<>
    <h1 className="text-2xl font-semibold">Appearance</h1>
    <Card title="Theme">
      <div className="flex gap-2">{(["auto", "light", "dark"] as const).map((t) => (
        <button key={t} onClick={() => setSettings({ ...settings, theme: t })} className={`btn flex-1 capitalize ${settings.theme === t ? "bg-[#0a84ff]" : "bg-white/10"}`}>{t}</button>))}</div>
    </Card>
    <Card title="Wallpaper">
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">{wallpapers.map((w) => (
        <button key={w.id} onClick={() => setSettings({ ...settings, wallpaper: w.id })} className={`rounded-xl border p-3 text-left ${settings.wallpaper === w.id ? "border-[#0a84ff] bg-[#0a84ff]/15" : "border-white/10 hover:bg-white/10"}`}>
          <div className="text-sm font-medium">{w.name}</div><div className="text-xs text-white/40">{w.category}</div></button>))}</div>
      <p className="mt-2 text-xs text-white/40">Wallpapers are bundled with the TV app. Images you import on the TV stay on the TV.</p>
    </Card>
    <Card title="Style">
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Accent color"><div className="flex items-center gap-3"><input type="color" value={settings.accent} onChange={(e) => setSettings({ ...settings, accent: e.target.value })} className="h-10 w-14 rounded bg-transparent" /><span className="font-mono text-sm text-white/60">{settings.accent}</span></div></Field>
        <Field label={`Animation intensity (${Math.round(settings.animationIntensity * 100)}%)`} hint="Lower this if the TV feels sluggish."><input className="w-full" type="range" min={0} max={1} step={0.1} value={settings.animationIntensity} onChange={(e) => setSettings({ ...settings, animationIntensity: Number(e.target.value) })} /></Field>
      </div>
      <div className="mt-4"><SaveBar saved={saved} error={error} onSave={() => save({ theme: settings.theme, wallpaper: settings.wallpaper, accent: settings.accent, animationIntensity: settings.animationIntensity })} /></div>
    </Card>
  </>);
}
