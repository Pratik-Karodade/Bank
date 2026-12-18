import { useState } from "react";
import { Link } from "react-router-dom";
import { ApiError, fetchHistory } from "../api/bank";
import { PageHeading } from "../components/Illustrations";
import Pagination from "../components/Pagination";
import { useLoad } from "../components/useLoad";
import { formatDate, formatMoney } from "../constants";
import type { TxFilter } from "../types";

const FILTERS: [TxFilter, string][] = [["ALL", "All"], ["CREDIT", "Money in (credits)"], ["DEBIT", "Money out (debits)"]];

/** Every credit and debit across all of the customer's accounts. */
export default function HistoryPage() {
  const [page, setPage] = useState(0);
  const [type, setType] = useState<TxFilter>("ALL");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const { data, status, error } = useLoad((s) => fetchHistory(page, type, from, to, s), [page, type, from, to]);
  const reset = (f: () => void) => { f(); setPage(0); };

  return (
    <section>
      <PageHeading icon="history" title="Transaction history" tagline="All money in and out, across every account." />
      <div className="filters" role="group" aria-label="Transaction type">
        {FILTERS.map(([v, label]) => (
          <button key={v} type="button" className={type === v ? "selected" : ""} aria-pressed={type === v} onClick={() => reset(() => setType(v))}>{label}</button>
        ))}
      </div>
      <div className="toolbar">
        <label>From <input type="date" value={from} max={to || undefined} onChange={(e) => reset(() => setFrom(e.target.value))} /></label>
        <label>To <input type="date" value={to} min={from || undefined} onChange={(e) => reset(() => setTo(e.target.value))} /></label>
        {(from || to) && <button type="button" onClick={() => reset(() => { setFrom(""); setTo(""); })}>Clear dates</button>}
      </div>
      {status === "loading" && <p role="status">Loading transactions…</p>}
      {status === "error" && <p role="alert" className="notice error">
        {error instanceof ApiError && error.status === 400 ? "Check the filters and try again." : "Could not load your transactions."}</p>}
      {status === "ready" && data && (data.items.length === 0 ? <p>No transactions match.</p> : (
        <table>
          <thead><tr><th>Date</th><th>Account</th><th>Description</th><th className="num">Credit</th><th className="num">Debit</th><th className="num">Balance</th></tr></thead>
          <tbody>
            {data.items.map((t) => (
              <tr key={t.id}>
                <td>{formatDate(t.occurredAt)}</td>
                <td><Link to={`/accounts/${t.accountNumber}`}>{t.accountNumber}</Link></td>
                <td>{t.description}</td>
                <td className="num credit">{t.type === "CREDIT" ? "+" + formatMoney(t.amount) : ""}</td>
                <td className="num debit">{t.type === "DEBIT" ? "−" + formatMoney(t.amount) : ""}</td>
                <td className="num">{formatMoney(t.balanceAfter)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ))}
      {data && <p className="muted">{data.totalElements} transactions</p>}
      {data && <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />}
    </section>
  );
}
