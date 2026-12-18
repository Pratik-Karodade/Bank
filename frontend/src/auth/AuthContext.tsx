import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { fetchSession, login as apiLogin, logout as apiLogout } from "../api/bank";
import type { Role, Session } from "../types";

interface AuthState {
  session: Session | null;
  loading: boolean;
  login: (username: string, password: string, role: Role) => Promise<void>;
  logout: () => Promise<void>;
  /** Call when any API request answers 401 (session expired). */
  expire: () => void;
}
const Ctx = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [session, setSession] = useState<Session | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const ctrl = new AbortController();
    fetchSession(ctrl.signal).then(setSession).catch(() => setSession(null)).finally(() => { if (!ctrl.signal.aborted) setLoading(false); });
    return () => ctrl.abort();
  }, []);

  const login = useCallback(async (u: string, p: string, r: Role) => { setSession(await apiLogin(u, p, r)); }, []);
  const logout = useCallback(async () => { try { await apiLogout(); } finally { setSession(null); } }, []);
  const expire = useCallback(() => setSession(null), []);

  return <Ctx.Provider value={{ session, loading, login, logout, expire }}>{children}</Ctx.Provider>;
}

export function useAuth(): AuthState {
  const v = useContext(Ctx);
  if (!v) throw new Error("useAuth outside AuthProvider");
  return v;
}
