import { useEffect, useState } from "react";
import { ApiError } from "../api/bank";
import { useAuth } from "../auth/AuthContext";
import type { LoadStatus } from "../types";

/** Runs a fetch with abort + loading/error state; a 401 ends the session (back to login). */
export function useLoad<T>(fetcher: (signal: AbortSignal) => Promise<T>, deps: unknown[]) {
  const { expire } = useAuth();
  const [data, setData] = useState<T | null>(null);
  const [status, setStatus] = useState<LoadStatus>("loading");
  const [error, setError] = useState<ApiError | null>(null);

  useEffect(() => {
    const ctrl = new AbortController();
    setStatus("loading");
    fetcher(ctrl.signal)
      .then((d) => { setData(d); setStatus("ready"); })
      .catch((e) => {
        if (ctrl.signal.aborted) return;
        if (e instanceof ApiError && e.status === 401) { expire(); return; }
        setError(e instanceof ApiError ? e : null); setStatus("error");
      });
    return () => ctrl.abort();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  return { data, status, error };
}
