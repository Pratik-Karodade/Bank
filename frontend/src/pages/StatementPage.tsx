import { PageHeading } from "../components/Illustrations";
import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ApiError, fetchStatement } from "../api/bank";
import Pagination from "../components/Pagination";
import { useLoad } from "../components/useLoad";
import { formatDate, formatMoney } from "../constants";

export default function StatementPage() {
  const { accountNumber = "" } = useParams();
  const [page, setPage] = useState(0);
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const { data, status, error } = useLoad((s) => fetchStatement(accountNumber, page, from, to, s), [accountNumber, page, from, to]);

  return (
    <section>
      <p><Link to="/accounts">← My accounts</Link></p>
      <PageHeading icon="statement" title={`Statement – ${accountNumber}`} tagline="Every penny, clearly accounted for." />
      <div className="toolbar">
        <label>From <input type="date" value={from} max={to || undefined} onChange={(e) => { setFrom(e.target.value); setPage(0); }} /></label>
        <label>To <input type="date" value={to} min={from || undefined} onChange={(e) => { setTo(e.target.value); setPage(0); }} /></label>
        {(from || to) && <button type="button" onClick={() => { setFrom(""); setTo(""); setPage(0); }}>Clear</button>}
      </div>
      {status === "loading" && <p role="status">Loading statement…</p>}
      {status === "error" && <p role="alert" className="notice error">
        {error instanceof ApiError && error.status === 404 ? "Account not found." : "Could not load the statement."}</p>}
      {status === "ready" && data && (data.items.length === 0 ? <p>No transactions in this period.</p> : (
        <table>
          <thead><tr><th>Date</th><th>Description</th><th className="num">Money in</th><th className="num">Money out</th><th className="num">Balance</th></tr></thead>
          <tbody>
            {data.items.map((t) => (
              <tr key={t.id}>
                <td>{formatDate(t.occurredAt)}</td><td>{t.description}</td>
                <td className="num">{t.type === "CREDIT" ? formatMoney(t.amount) : ""}</td>
                <td className="num">{t.type === "DEBIT" ? formatMoney(t.amount) : ""}</td>
                <td className="num">{formatMoney(t.balanceAfter)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ))}
      {data && <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />}
    </section>
  );
}
