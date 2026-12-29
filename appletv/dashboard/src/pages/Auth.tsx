import { useState } from "react";
import { api } from "../api";
import { Field, Notice } from "../ui";

export function AuthScreen({ setupRequired, onDone }: { setupRequired: boolean; onDone: () => void }) {
  const [email, setEmail] = useState(""); const [password, setPassword] = useState("");
  const [error, setError] = useState(""); const [busy, setBusy] = useState(false);
  const submit = async (e: React.FormEvent) => {
    e.preventDefault(); setBusy(true); setError("");
    try { await api(setupRequired ? "/auth/register" : "/auth/login", { method: "POST", body: { email, password } }); onDone(); }
    catch (err) { setError((err as Error).message); } finally { setBusy(false); }
  };
  return (
    <div className="grid min-h-screen place-items-center p-4">
      <form onSubmit={submit} className="glass w-full max-w-sm space-y-4 p-6">
        <div><h1 className="text-xl font-semibold">Apple TV Control Center</h1>
          <p className="text-sm text-white/50">{setupRequired ? "Create your owner account (first-time setup)." : "Sign in to manage your Fire TV."}</p></div>
        <Field label="Email"><input className="input" type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} required /></Field>
        <Field label="Password" hint={setupRequired ? "At least 10 characters." : undefined}>
          <input className="input" type="password" autoComplete={setupRequired ? "new-password" : "current-password"} value={password} onChange={(e) => setPassword(e.target.value)} required minLength={setupRequired ? 10 : 1} /></Field>
        {error && <Notice kind="error">{error}</Notice>}
        <button className="btn-primary w-full" disabled={busy}>{busy ? "Please wait…" : setupRequired ? "Create account" : "Sign in"}</button>
      </form>
    </div>
  );
}
