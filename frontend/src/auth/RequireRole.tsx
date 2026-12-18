import { Navigate } from "react-router-dom";
import type { Role } from "../types";
import { useAuth } from "./AuthContext";

export const homeFor = (role: Role) => (role === "ADMIN" ? "/admin/accounts" : "/accounts");

/** Route guard. The server enforces the same rules; this only decides what the UI shows. */
export default function RequireRole({ role, children }: { role: Role; children: React.ReactNode }) {
  const { session, loading } = useAuth();
  if (loading) return <p role="status">Loading…</p>;
  if (!session) return <Navigate to="/login" replace />;
  if (session.role !== role) return <Navigate to={homeFor(session.role)} replace />;
  return <>{children}</>;
}
