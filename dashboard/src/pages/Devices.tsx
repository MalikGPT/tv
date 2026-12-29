import { useEffect, useState } from "react";
import { api, type Device } from "../api";
import { ago, Badge, Card, Field, Notice } from "../ui";

export function Devices() {
  const [list, setList] = useState<Device[] | null>(null); const [err, setErr] = useState("");
  const [code, setCode] = useState(""); const [name, setName] = useState(""); const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const [open, setOpen] = useState<string | null>(null);
  const load = () => api<Device[]>("/devices").then(setList).catch((e) => setErr(e.message));
  useEffect(() => { load(); const t = setInterval(load, 15000); return () => clearInterval(t); }, []);

  const approve = async (e: React.FormEvent) => {
    e.preventDefault(); setMsg(null);
    try { const r = await api("/devices/approve", { method: "POST", body: { code, name: name || undefined } }); setMsg({ ok: true, t: `"${r.name}" approved. It will finish connecting within a few seconds.` }); setCode(""); setName(""); load(); }
    catch (e2) { setMsg({ ok: false, t: (e2 as Error).message }); }
  };
  const rename = async (d: Device) => { const n = prompt("New device name", d.name); if (n?.trim()) { await api(`/devices/${d.id}`, { method: "PATCH", body: { name: n } }); load(); } };
  const revoke = async (d: Device) => { if (confirm(`Revoke access for "${d.name}"? It will stop working until paired again.`)) { await api(`/devices/${d.id}/revoke`, { method: "POST", body: {} }); load(); } };
  const remove = async (d: Device) => { if (confirm(`Remove "${d.name}" permanently?`)) { await api(`/devices/${d.id}`, { method: "DELETE" }); load(); } };

  return (<>
    <h1 className="text-2xl font-semibold">Devices</h1>
    <Card title="Pair a new Fire TV">
      <p className="mb-3 text-sm text-white/50">On the TV: Settings → Apple Assistant → Connect to Dashboard. Enter the code it shows. Codes expire after 10 minutes and work once.</p>
      <form onSubmit={approve} className="grid gap-3 sm:grid-cols-[1fr_1fr_auto] sm:items-end">
        <Field label="Pairing code"><input className="input font-mono uppercase tracking-widest" maxLength={12} value={code} onChange={(e) => setCode(e.target.value)} placeholder="ABCD2345" required /></Field>
        <Field label="Device name (optional)"><input className="input" maxLength={60} value={name} onChange={(e) => setName(e.target.value)} placeholder="Living Room" /></Field>
        <button className="btn-primary" disabled={code.trim().length < 4}>Approve</button>
      </form>
      {msg && <div className="mt-3"><Notice kind={msg.ok ? "ok" : "error"}>{msg.t}</Notice></div>}
    </Card>
    <Card title="Paired devices">
      {err && <Notice kind="error">{err}</Notice>}
      {list && list.length === 0 && <p className="text-sm text-white/50">No devices paired yet.</p>}
      <ul className="divide-y divide-white/10">{(list ?? []).map((d) => (
        <li key={d.id} className="py-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div><div className="font-medium">{d.name}</div><div className="text-xs text-white/40">Last connected {ago(d.lastSeen)}</div></div>
            <div className="flex flex-wrap items-center gap-2">
              {d.status === "active" ? <Badge tone="green">Authorized</Badge> : d.status === "revoked" ? <Badge tone="red">Revoked</Badge> : <Badge tone="yellow">Waiting for TV</Badge>}
              <button className="btn-ghost" onClick={() => setOpen(open === d.id ? null : d.id)}>Info</button>
              <button className="btn-ghost" onClick={() => rename(d)}>Rename</button>
              {d.status !== "revoked" && <button className="btn-danger" onClick={() => revoke(d)}>Revoke</button>}
              <button className="btn-danger" onClick={() => remove(d)}>Remove</button>
            </div>
          </div>
          {open === d.id && <dl className="mt-2 grid grid-cols-2 gap-1 rounded-xl bg-black/30 p-3 text-xs text-white/60">
            <dt>App version</dt><dd>{d.info.appVersion ?? "unknown"}</dd><dt>Device model</dt><dd>{d.info.deviceModel ?? "unknown"}</dd>
            <dt>Fire OS</dt><dd>{d.info.osVersion ?? "unknown"}</dd><dt>Voices installed</dt><dd>{d.info.installedVoices?.length ?? "not reported yet"}</dd>
            <dt>Paired</dt><dd>{new Date(d.createdAt).toLocaleString()}</dd></dl>}
        </li>))}</ul>
    </Card>
  </>);
}
