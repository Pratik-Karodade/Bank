import { PageHeading } from "../components/Illustrations";
import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ApiError, fetchMyAccounts, transfer } from "../api/bank";
import { useAuth } from "../auth/AuthContext";
import { formatMoney } from "../constants";
import type { Account, TransferReceipt } from "../types";

const MESSAGES: Record<string, string> = {
  INSUFFICIENT_FUNDS: "Insufficient funds in the selected account.",
  DESTINATION_NOT_FOUND: "The destination account was not found.",
  SAME_ACCOUNT: "Choose a different destination account.",
  ACCOUNT_NOT_ACTIVE: "Both accounts must be active.",
  ACCOUNT_NOT_FOUND: "Source account not found.",
  VALIDATION_FAILED: "Please check the details: use an 8-digit account number and an amount with at most 2 decimals.",
};

export default function TransferPage() {
  const { expire } = useAuth();
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [from, setFrom] = useState("");
  // The chatbot can link here with ?to=&amount= to pre-fill the form; the customer still has to press Send.
  const [params] = useSearchParams();
  const [to, setTo] = useState(() => (/^\d{8}$/.test(params.get("to") ?? "") ? params.get("to")! : ""));
  const [amount, setAmount] = useState(() => (/^\d{1,12}(\.\d{1,2})?$/.test(params.get("amount") ?? "") ? params.get("amount")! : ""));
  const [reference, setReference] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [receipt, setReceipt] = useState<TransferReceipt | null>(null);
  const [busy, setBusy] = useState(false);

  const load = (signal?: AbortSignal) =>
    fetchMyAccounts(signal).then((a) => { setAccounts(a); setFrom((f) => f || a.find((x) => x.status === "ACTIVE")?.accountNumber || ""); })
      .catch((e) => { if (e instanceof ApiError && e.status === 401) expire(); });
  useEffect(() => { const c = new AbortController(); load(c.signal); return () => c.abort(); }, []); // eslint-disable-line

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null); setReceipt(null); setBusy(true);
    try {
      const r = await transfer({ fromAccount: from, toAccount: to.trim(), amount: Number(amount), reference: reference.trim() || undefined });
      setReceipt(r); setTo(""); setAmount(""); setReference("");
      await load();
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) { expire(); return; }
      setError(err instanceof ApiError ? (MESSAGES[err.body?.error ?? ""] ?? "Transfer failed.") : "Transfer failed.");
    } finally { setBusy(false); }
  };

  const valid = /^\d{8}$/.test(to.trim()) && /^\d{1,12}(\.\d{1,2})?$/.test(amount) && Number(amount) >= 0.01 && from !== "";

  return (
    <section>
      <PageHeading icon="transfer" title="Transfer money" tagline="Send money to friends and family in a few clicks." />
      <form onSubmit={submit} className="form">
        <label>From account
          <select value={from} onChange={(e) => setFrom(e.target.value)} required>
            {accounts.filter((a) => a.status === "ACTIVE").map((a) => (
              <option key={a.accountNumber} value={a.accountNumber}>{a.accountNumber} ({a.type.toLowerCase()}) – {formatMoney(a.balance)}</option>
            ))}
          </select>
        </label>
        <label>To account number
          <input value={to} onChange={(e) => setTo(e.target.value)} inputMode="numeric" pattern="\d{8}" maxLength={8} required />
        </label>
        <label>Amount (£)
          <input value={amount} onChange={(e) => setAmount(e.target.value)} inputMode="decimal" required />
        </label>
        <label>Reference (optional)
          <input value={reference} onChange={(e) => setReference(e.target.value)} maxLength={100} />
        </label>
        {error && <p role="alert" className="notice error">{error}</p>}
        {receipt && <p role="status" className="notice ok">
          Sent {formatMoney(receipt.amount)} to {receipt.toAccount}. New balance {formatMoney(receipt.fromBalanceAfter)}. Ref {receipt.transferRef.slice(0, 8)}.
        </p>}
        <button type="submit" disabled={busy || !valid}>{busy ? "Sending…" : "Send money"}</button>
      </form>
      <p><Link to="/accounts">← My accounts</Link></p>
    </section>
  );
}
