import { useEffect, useRef } from "react";
import type { SupportMessage } from "../types";

const time = (iso: string) => new Date(iso).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });

/** Support-chat transcript. `mine` is the sender role that renders on the right-hand side. */
export default function MessageLog({ messages, mine, empty }: { messages: SupportMessage[]; mine: SupportMessage["sender"]; empty: string }) {
  const end = useRef<HTMLDivElement>(null);
  useEffect(() => { end.current?.scrollIntoView?.({ block: "end" }); }, [messages.length]);
  return (
    <div className="chat-log" role="log" aria-live="polite">
      {messages.length === 0 && <div className="msg system">{empty}</div>}
      {messages.map((m) => (
        <div key={m.id} className={`msg ${m.sender === "SYSTEM" ? "system" : m.sender === mine ? "me" : "them"}`}>
          {m.body}
          {m.sender !== "SYSTEM" && <small>{m.sender === mine ? "You" : m.senderName} · {time(m.sentAt)}</small>}
        </div>
      ))}
      <div ref={end} />
    </div>
  );
}
