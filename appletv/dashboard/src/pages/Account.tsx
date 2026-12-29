import { useEffect, useState } from "react";
import { api } from "../api";
import { ago, Badge, Card, Field, Notice } from "../ui";

export function Account({ email, onSignedOut }: { email: string; onSignedOut: () => void }) {
  const [cur, setCur] = useState(""); const [next, setNext] = useState(""); const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const [sessions, setSessions] = useState<any[]>([]);
  const load = () => api("/auth/sessions").then(setSessions).catch(() => {});
  useEffect(() => { load(); }, []);
  const change = async (e: React.FormEvent) => {
    e.preventDefault(); setMsg(null);
    try { await api("/auth/password", { method: "POST", body: { currentPassword: cur, newPassword: next } }); setMsg({ ok: true, t: "Password changed. Other sessions were signed out." }); setCur(""); setNext(""); load(); }
    catch (err) { setMsg({ ok: false, t: (err as Error).message }); }
  };
  const logout = async () => { await api("/auth/logout", { method: "POST", body: {} }); onSignedOut(); };
  return (<>
    <h1 className="text-2xl font-semibold">Account</h1>
    <Card title="Signed in" right={<button className="btn-ghost" onClick={logout}>Sign out</button>}><p className="text-sm text-white/70">{email}</p></Card>
    <Card title="Change password">
      <form onSubmit={change} className="grid gap-3 sm:grid-cols-2">
        <Field label="Current password"><input className="input" type="password" autoComplete="current-password" value={cur} onChange={(e) => setCur(e.target.value)} required /></Field>
        <Field label="New password (10+ characters)"><input className="input" type="password" autoComplete="new-password" minLength={10} value={next} onChange={(e) => setNext(e.target.value)} required /></Field>
        <div className="sm:col-span-2"><button className="btn-primary">Update password</button></div>
      </form>
      {msg && <div className="mt-3"><Notice kind={msg.ok ? "ok" : "error"}>{msg.t}</Notice></div>}
    </Card>
    <Card title="Active sessions">
      <ul className="divide-y divide-white/10">{sessions.map((s) => (
        <li key={s.id} className="flex items-center justify-between gap-2 py-2 text-sm">
          <div className="min-w-0"><div className="truncate">{s.userAgent || "Unknown browser"}</div><div className="text-xs text-white/40">Started {ago(s.createdAt)}</div></div>
          {s.current ? <Badge tone="green">This device</Badge> : <button className="btn-danger" onClick={async () => { await api(`/auth/sessions/${s.id}`, { method: "DELETE" }); load(); }}>Sign out</button>}
        </li>))}</ul>
    </Card>
  </>);
}
