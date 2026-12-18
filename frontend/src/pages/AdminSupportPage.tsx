import { useRef, useState } from "react";
import { ApiError, adminCloseChat, adminReply, fetchAdminThread, fetchInbox } from "../api/bank";
import { useAuth } from "../auth/AuthContext";
import { mergeById } from "../components/ChatWidget";
import { PageHeading } from "../components/Illustrations";
import MessageLog from "../components/MessageLog";
import { usePolling } from "../components/usePolling";
import type { AdminThread, InboxItem } from "../types";

type Filter = "OPEN" | "CLOSED" | "ALL";

/** Staff inbox: live customer conversations on the left, the selected transcript and reply box on the right. */
export default function AdminSupportPage() {
  const { expire } = useAuth();
  const [filter, setFilter] = useState<Filter>("OPEN");
  const [inbox, setInbox] = useState<InboxItem[] | null>(null);
  const [selected, setSelected] = useState<number | null>(null);
  const [thread, setThread] = useState<AdminThread | null>(null);
  const [text, setText] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const after = useRef(0);

  const fail = (e: unknown, msg: string) => {
    if (e instanceof ApiError && e.status === 401) { expire(); return; }
    setError(msg);
  };

  usePolling(async (signal) => {
    try { setInbox(await fetchInbox(filter, signal)); setError(null); } catch (e) { if (!signal.aborted) fail(e, "Could not refresh the inbox."); }
  }, 4000, true, [filter]);

  const pollThread = async (signal?: AbortSignal) => {
    if (selected === null) return;
    const id = selected;
    try {
      const t = await fetchAdminThread(id, after.current, signal);
      if (id !== selected) return;
      if (t.messages.length) after.current = t.messages[t.messages.length - 1].id;
      setThread((old) => (old && old.id === t.id ? { ...t, messages: mergeById(old.messages, t.messages) } : t));
    } catch (e) { if (!signal?.aborted) fail(e, "Could not load this conversation."); }
  };
  usePolling(pollThread, 2000, selected !== null, [selected]);

  const select = (id: number) => { after.current = 0; setThread(null); setSelected(id); setText(""); };

  const send = async (e: React.FormEvent) => {
    e.preventDefault();
    const body = text.trim();
    if (!body || selected === null || busy) return;
    setBusy(true);
    try { await adminReply(selected, body); setText(""); await pollThread(); }
    catch (err) { fail(err, err instanceof ApiError && err.body?.error === "CONVERSATION_CLOSED" ? "This chat has been closed." : "Reply could not be sent."); }
    finally { setBusy(false); }
  };
  const close = async () => {
    if (selected === null) return;
    try { await adminCloseChat(selected); await pollThread(); } catch (err) { fail(err, "Could not close the chat."); }
  };

  return (
    <section>
      <PageHeading icon="chat" title="Support chat" tagline="Talk to customers live." />
      <div className="filters" role="group" aria-label="Conversation filter">
        {(["OPEN", "CLOSED", "ALL"] as Filter[]).map((f) => (
          <button key={f} type="button" className={filter === f ? "selected" : ""} aria-pressed={filter === f} onClick={() => setFilter(f)}>
            {f === "OPEN" ? "Open" : f === "CLOSED" ? "Closed" : "All"}</button>
        ))}
      </div>
      {error && <p role="alert" className="notice error">{error}</p>}
      <div className="support-grid">
        <ul className="inbox" aria-label="Conversations">
          {inbox === null && <li role="status" className="muted" style={{ padding: ".6rem" }}>Loading…</li>}
          {inbox?.length === 0 && <li className="muted" style={{ padding: ".6rem" }}>No conversations.</li>}
          {inbox?.map((c) => (
            <li key={c.id}>
              <button type="button" aria-current={selected === c.id} onClick={() => select(c.id)}>
                <strong>{c.customerName}</strong> <span className="muted">{c.customerRef}</span>
                {c.waitingForAgent && <> <span className="waiting">● waiting</span></>}
                {c.status === "CLOSED" && <> <span className="badge closed">Closed</span></>}
                <span className="preview">{c.lastMessage}</span>
              </button>
            </li>
          ))}
        </ul>
        <div className="thread">
          {!thread ? <p className="muted" style={{ padding: "1rem" }}>{selected === null ? "Select a conversation." : "Loading…"}</p> : (
            <>
              <div className="thread-head">
                <span><strong>{thread.customerName}</strong> <span className="muted">{thread.customerRef}</span></span>
                {thread.status === "OPEN" ? <button type="button" onClick={() => void close()}>Close chat</button> : <span className="badge closed">Closed</span>}
              </div>
              <MessageLog messages={thread.messages} mine="ADMIN" empty="No messages." />
              <form className="chat-form" onSubmit={(e) => void send(e)}>
                <input value={text} onChange={(e) => setText(e.target.value)} maxLength={1000} disabled={thread.status !== "OPEN"}
                  placeholder={thread.status === "OPEN" ? "Reply to customer…" : "This chat is closed"} aria-label="Reply to customer" />
                <button type="submit" disabled={busy || thread.status !== "OPEN" || !text.trim()}>Send</button>
              </form>
            </>
          )}
        </div>
      </div>
    </section>
  );
}
