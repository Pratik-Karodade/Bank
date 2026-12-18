import { HeroIllustration } from "../components/Illustrations";
import { useState } from "react";
import { Navigate } from "react-router-dom";
import { ApiError } from "../api/bank";
import { useAuth } from "../auth/AuthContext";
import { homeFor } from "../auth/RequireRole";
import type { Role } from "../types";

export default function LoginPage() {
  const { session, login } = useAuth();
  const [role, setRole] = useState<Role>("USER");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  if (session) return <Navigate to={homeFor(session.role)} replace />;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true); setError(null);
    try { await login(username.trim(), password, role); }
    catch (err) {
      setError(err instanceof ApiError && err.status === 401 ? "Invalid username or password."
        : err instanceof ApiError && err.status === 429 ? "Too many failed attempts. Try again later."
        : "Could not sign in. Please try again.");
      setPassword("");
    } finally { setBusy(false); }
  };

  return (
    <div className="login-wrap">
    <aside className="login-hero">
      <HeroIllustration />
      <h2>Save smart. Dream big.</h2>
      <p>Welcome to Calderbridge Bank, where every coin gets a cosy home and every goal gets a little closer.</p>
    </aside>
    <section className="login">
      <h1>Welcome back 👋</h1>
      <p className="tagline">Sign in to see how your money is growing.</p>
      <div className="filters" role="tablist" aria-label="Login type">
        {(["USER", "ADMIN"] as Role[]).map((r) => (
          <button key={r} type="button" role="tab" aria-selected={role === r}
                  className={role === r ? "selected" : ""} onClick={() => { setRole(r); setError(null); }}>
            {r === "USER" ? "Customer login" : "Admin login"}
          </button>
        ))}
      </div>
      <form onSubmit={submit} className="form">
        <label>Username
          <input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" required maxLength={40} />
        </label>
        <label>Password
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
                 autoComplete="current-password" required maxLength={200} />
        </label>
        {error && <p role="alert" className="notice error">{error}</p>}
        <button type="submit" disabled={busy}>{busy ? "Signing in…" : `Sign in as ${role === "USER" ? "customer" : "admin"}`}</button>
      </form>
    </section>
    </div>
  );
}
