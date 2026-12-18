import { PageHeading } from "../components/Illustrations";
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { fetchCustomers, searchCustomers } from "../api/bank";
import Pagination from "../components/Pagination";
import StatusFilter from "../components/StatusFilter";
import { PAGE_SIZE, formatMoney, formatStatus } from "../constants";
import type { CustomerStatus, CustomerSummary, LoadStatus } from "../types";

export default function CustomersPage() {
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState<"ALL" | CustomerStatus>("ALL");
  const [input, setInput] = useState("");
  const [query, setQuery] = useState("");
  const [rows, setRows] = useState<CustomerSummary[]>([]);
  const [totalPages, setTotalPages] = useState(0);
  const [load, setLoad] = useState<LoadStatus>("loading");

  useEffect(() => {
    const ctrl = new AbortController();
    setLoad("loading");
    const run = query
      ? searchCustomers(query, ctrl.signal).then((r) => { setRows(r); setTotalPages(0); })
      : fetchCustomers(page, PAGE_SIZE, status, ctrl.signal).then((r) => { setRows(r.items); setTotalPages(r.totalPages); });
    run.then(() => setLoad("ready")).catch((e) => { if (!ctrl.signal.aborted) { console.error(e); setLoad("error"); } });
    return () => ctrl.abort();
  }, [page, status, query]);

  const submit = (e: React.FormEvent) => { e.preventDefault(); setPage(0); setQuery(input.trim()); };
  const clear = () => { setInput(""); setQuery(""); setPage(0); };

  return (
    <section>
      <PageHeading icon="people" title="Customers" tagline="The people who trust Calderbridge." />
      <form className="toolbar" onSubmit={submit} role="search">
        <label htmlFor="search" className="visually-hidden">Search customers by name or email</label>
        <input id="search" type="search" value={input} onChange={(e) => setInput(e.target.value)}
               placeholder="Search name or email" maxLength={100} />
        <button type="submit">Search</button>
        {(query || input) && <button type="button" onClick={clear}>Clear</button>}
      </form>
      {!query && <StatusFilter value={status} onChange={(s) => { setStatus(s); setPage(0); }} />}

      {load === "loading" && <p role="status">Loading customers…</p>}
      {load === "error" && <p role="alert" className="notice error">Could not load customers. Please try again.</p>}
      {load === "ready" && rows.length === 0 && <p>No customers found.</p>}
      {load === "ready" && rows.length > 0 && (
        <table>
          <thead><tr><th>Name</th><th>Branch</th><th className="num">Opening deposit</th><th>Status</th></tr></thead>
          <tbody>
            {rows.map((c) => (
              <tr key={c.customerRef}>
                <td><Link to={`/customers/${c.customerRef}`}>{c.lastName}, {c.firstName}</Link></td>
                <td>{c.branchName ?? "—"}</td>
                <td className="num">{formatMoney(c.openingDeposit)}</td>
                <td><span className={`badge ${c.status.toLowerCase()}`}>{formatStatus(c.status)}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {!query && <Pagination page={page} totalPages={totalPages} onChange={setPage} />}
    </section>
  );
}
