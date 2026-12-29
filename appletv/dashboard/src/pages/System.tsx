import { useEffect, useState } from "react";
import { api, type Device } from "../api";
import { ago, Badge, Card } from "../ui";

export function System() {
  const [health, setHealth] = useState<"ok" | "down" | null>(null); const [devices, setDevices] = useState<Device[]>([]);
  useEffect(() => {
    api("/health").then(() => setHealth("ok")).catch(() => setHealth("down"));
    api<Device[]>("/devices").then(setDevices).catch(() => {});
  }, []);
  return (<>
    <h1 className="text-2xl font-semibold">System</h1>
    <Card title="Backend connection">{health === null ? "Checking…" : health === "ok" ? <Badge tone="green">Healthy</Badge> : <Badge tone="red">Unreachable</Badge>}</Card>
    <Card title="Fire TV apps">
      {devices.length === 0 && <p className="text-sm text-white/50">No devices paired.</p>}
      <ul className="divide-y divide-white/10">{devices.map((d) => (
        <li key={d.id} className="py-2 text-sm"><div className="font-medium">{d.name}</div>
          <div className="text-xs text-white/50">App {d.info.appVersion ?? "?"} · {d.info.deviceModel ?? "unknown model"} · Fire OS {d.info.osVersion ?? "?"} · last sync {ago(d.lastSeen)}</div></li>))}</ul>
    </Card>
    <Card title="Data retention">
      <ul className="list-disc space-y-1 pl-5 text-sm text-white/70">
        <li>The server stores your account, encrypted OpenRouter key, settings, and paired-device records.</li>
        <li>Assistant conversations are relayed to OpenRouter and are not stored on the server. History lives only on the TV and can be cleared there.</li>
        <li>Expired pairing codes are deleted automatically. Revoking or removing a device deletes its token.</li>
      </ul>
    </Card>
  </>);
}
