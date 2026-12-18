import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ApiError, askChatbot, closeMySupport, fetchMySupport, sendSupportMessage } from "../api/bank";
import { useAuth } from "../auth/AuthContext";
import MessageLog from "./MessageLog";
import { usePolling } from "./usePolling";
import type { BotAction, CustomerThread, SupportMessage } from "../types";

interface BotLine { who: "me" | "bot"; text: string; actions?: BotAction[] }
type Tab = "bot" | "agent";

/** Floating help for customers: an assistant that answers banking questions, and a live chat with bank staff. */
export default function ChatWidget() {
  const [open, setOpen] = useState(false);
  const [tab, setTab] = useState<Tab>("bot");

  if (!open) return <button type="button" className="chat-fab" onClick={() => setOpen(true)} aria-label="Open chat help">💬 Help</button>;
  return (
    <aside className="chat-panel" aria-label="Chat help">
      <div className="chat-head"><strong>Calderbridge help</strong>
        <button type="button" onClick={() => setOpen(false)} aria-label="Minimise chat">✕</button></div>
      <div className="chat-tabs" role="tablist">
        <button role="tab" aria-selected={tab === "bot"} onClick={() => setTab("bot")}>Assistant</button>
        <button role="tab" aria-selected={tab === "agent"} onClick={() => setTab("agent")}>Live agent</button>
      </div>
      {/* Both panes stay mounted so the conversation survives switching tabs; only polling is gated. */}
      <div style={{ display: tab === "bot" ? "contents" : "none" }}><BotPane goAgent={() => setTab("agent")} /></div>
      <div style={{ display: tab === "agent" ? "contents" : "none" }}><AgentPane active={tab === "agent"} /></div>
    </aside>
  );
}

function BotPane({ goAgent }: { goAgent: () => void }) {
  const { expire } = useAuth();
  const navigate = useNavigate();
  const [lines, setLines] = useState<BotLine[]>([]);
  const [text, setText] = useState("");
  const [busy, setBusy] = useState(false);
  const started = useRef(false);
  const end = useRef<HTMLDivElement>(null);

  const ask = async (message: string, echo = true) => {
    if (echo) setLines((l) => [...l, { who: "me", text: message }]);
    setBusy(true);
    try {
      const r = await askChatbot(message);
      setLines((l) => [...l, { who: "bot", text: r.reply, actions: r.actions }]);
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) { expire(); return; }
      setLines((l) => [...l, { who: "bot", text: "Sorry, I couldn't answer that just now. Please try again." }]);
    } finally { setBusy(false); setTimeout(() => end.current?.scrollIntoView?.({ block: "end" }), 0); }
  };
  useEffect(() => {
    if (started.current) return;
    started.current = true;
    void ask("hello", false);
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const act = (a: BotAction) => {
    if (a.kind === "ASK") void ask(a.target);
    else if (a.kind === "LIVE_AGENT") goAgent();
    else navigate(a.target);
  };
  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    const m = text.trim();
    if (!m || busy) return;
    setText("");
    void ask(m);
  };

  return (
    <>
      <div className="chat-log" role="log" aria-live="polite">
        {lines.map((l, i) => (
          <div key={i} className={`msg ${l.who === "me" ? "me" : "them"}`}>
            {l.text}
            {l.actions && l.actions.length > 0 && (
              <div className="chat-actions">{l.actions.map((a) => <button key={a.label} type="button" onClick={() => act(a)}>{a.label}</button>)}</div>
            )}
          </div>
        ))}
        {busy && <div className="msg system" role="status">Typing…</div>}
        <div ref={end} />
      </div>
      <form className="chat-form" onSubmit={submit}>
        <input value={text} onChange={(e) => setText(e.target.value)} maxLength={500} placeholder="Ask about balance, transfers…" aria-label="Message to assistant" />
        <button type="submit" disabled={busy || !text.trim()}>Send</button>
      </form>
    </>
  );
}

function AgentPane({ active }: { active: boolean }) {
  const { expire } = useAuth();
  const [thread, setThread] = useState<CustomerThread>({ conversationId: null, status: null, agent: null, messages: [] });
  const [text, setText] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const cursor = useRef({ conv: null as number | null, after: 0 });

  // Poll with an "after id" cursor, so each poll only carries new messages. A new conversation replaces the old transcript.
  const poll = async (signal?: AbortSignal) => {
    try {
      const t = await fetchMySupport(cursor.current.after, signal);
      setError(null);
      const sameConv = t.conversationId === cursor.current.conv;
      if (t.conversationId !== null && (!sameConv || t.messages.length > 0)) {
        const last = t.messages.length ? t.messages[t.messages.length - 1].id : cursor.current.after;
        cursor.current = { conv: t.conversationId, after: Math.max(last, sameConv ? cursor.current.after : 0) };
        setThread((old) => ({
          ...t,
          messages: sameConv ? mergeById(old.messages, t.messages) : t.messages,
        }));
      } else {
        setThread((old) => ({ ...old, status: t.status, agent: t.agent }));
      }
    } catch (e) {
      if (signal?.aborted) return;
      if (e instanceof ApiError && e.status === 401) { expire(); return; }
      setError("Connection problem - retrying…");
    }
  };
  usePolling(poll, 2500, active, []);

  const send = async (e: React.FormEvent) => {
    e.preventDefault();
    const body = text.trim();
    if (!body || busy) return;
    setBusy(true);
    try {
      await sendSupportMessage(body);
      setText("");
      await poll();
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) { expire(); return; }
      setError("Your message could not be sent. Please try again.");
    } finally { setBusy(false); }
  };
  const end = async () => { try { await closeMySupport(); await poll(); } catch { setError("Could not end the chat."); } };

  const isOpen = thread.status === "OPEN";
  return (
    <>
      <MessageLog messages={thread.messages} mine="CUSTOMER"
        empty="Need a person? Send a message and a member of staff will reply here." />
      {error && <p role="alert" className="chat-note">{error}</p>}
      {thread.status === "CLOSED" && <p className="chat-note">This chat has ended. Send a message to start a new one.</p>}
      {isOpen && <div className="chat-note"><span>{thread.agent ? "Connected to a bank agent" : "Waiting for an agent…"}</span>
        <button type="button" onClick={() => void end()}>End chat</button></div>}
      <form className="chat-form" onSubmit={(e) => void send(e)}>
        <input value={text} onChange={(e) => setText(e.target.value)} maxLength={1000} placeholder="Message a bank agent…" aria-label="Message to bank agent" />
        <button type="submit" disabled={busy || !text.trim()}>Send</button>
      </form>
    </>
  );
}

export function mergeById(old: SupportMessage[], incoming: SupportMessage[]): SupportMessage[] {
  const seen = new Set(old.map((m) => m.id));
  return [...old, ...incoming.filter((m) => !seen.has(m.id))];
}
