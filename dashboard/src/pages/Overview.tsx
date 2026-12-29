import { useEffect, useState } from "react";
import { api } from "../api";
import { ago, Badge, Card, Notice } from "../ui";

export function Overview() {
  const [d, setD] = useState<any>(null); const [err, setErr] = useState("");
  const load = () => api("/overview").then(setD).catch((e) => setErr(e.message));
  useEffect(() => { load(); const t = setInterval(load, 30000); return () => clearInterval(t); }, []);
  if (err) return <Notice kind="error">{err}</Notice>;
  if (!d) return <p className="text-white/50">Loading…</p>;
  const online = (x: any) => x.lastSeen && Date.now() - new Date(x.lastSeen).getTime() < 5 * 60_000;
  return (<>
    <h1 className="text-2xl font-semibold">Overview</h1>
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <Card title="Backend"><Badge tone="green">Online</Badge></Card>
      <Card title="OpenRouter">{d.apiKeyConfigured ? <Badge tone="green">Key saved</Badge> : <Badge tone="yellow">No key</Badge>}</Card>
      <Card title="Model"><p className="break-all text-sm">{d.model ?? "Not selected"}</p></Card>
      <Card title="Last TV sync"><p className="text-sm">{ago(d.lastSync)}</p></Card>
    </div>
    <Card title="Fire TV devices" right={<a className="btn-ghost" href="#devices">Manage</a>}>
      {d.devices.length === 0 ? <p className="text-sm text-white/50">No devices yet. Open the app on your TV and pair it from the Devices page.</p> :
        <ul className="divide-y divide-white/10">{d.devices.map((x: any) => (
          <li key={x.id} className="flex items-center justify-between py-2 text-sm"><span>{x.name}</span>
            <span className="flex items-center gap-2 text-white/50">{ago(x.lastSeen)}
              {x.status === "revoked" ? <Badge tone="red">Revoked</Badge> : x.status === "pending" ? <Badge tone="yellow">Pending</Badge> : online(x) ? <Badge tone="green">Online</Badge> : <Badge tone="gray">Idle</Badge>}</span></li>))}</ul>}
    </Card>
    <Card title="Quick start">
      <ol className="list-decimal space-y-1 pl-5 text-sm text-white/70">
        <li className={d.apiKeyConfigured ? "line-through opacity-50" : ""}>Save your OpenRouter key in <a className="underline" href="#ai">AI Assistant</a>.</li>
        <li className={d.model ? "line-through opacity-50" : ""}>Pick a model and test the connection.</li>
        <li className={d.devices.length ? "line-through opacity-50" : ""}>Pair your Fire TV from <a className="underline" href="#devices">Devices</a>.</li>
      </ol>
    </Card>
  </>);
}
