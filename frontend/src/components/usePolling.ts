import { useEffect, useRef } from "react";

/** Calls `tick` now and then every `ms` while `active`; pauses while the tab is hidden; never overlaps ticks. */
export function usePolling(tick: (signal: AbortSignal) => Promise<void>, ms: number, active: boolean, deps: unknown[]) {
  const latest = useRef(tick);
  latest.current = tick;
  useEffect(() => {
    if (!active) return;
    const ctrl = new AbortController();
    let running = false;
    const run = async () => {
      if (running || document.hidden) return;
      running = true;
      try { await latest.current(ctrl.signal); } catch { /* transient; next tick retries */ } finally { running = false; }
    };
    void run();
    const id = setInterval(run, ms);
    return () => { ctrl.abort(); clearInterval(id); };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [active, ms, ...deps]);
}
