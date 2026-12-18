import { PageHeading } from "../components/Illustrations";
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ApiError, fetchBranch, fetchCustomer, fetchNotes } from "../api/bank";
import { NOTE_TYPE_LABELS, formatDate, formatMoney, formatStatus } from "../constants";
import type { BranchSummary, CustomerDetail, CustomerNote, LoadStatus } from "../types";

export default function CustomerDetailPage() {
  const { customerRef = "" } = useParams();
  const [customer, setCustomer] = useState<CustomerDetail | null>(null);
  const [notes, setNotes] = useState<CustomerNote[]>([]);
  const [branch, setBranch] = useState<BranchSummary | null>(null);
  const [load, setLoad] = useState<LoadStatus>("loading");
  const [notFound, setNotFound] = useState(false);

  useEffect(() => {
    const ctrl = new AbortController();
    setLoad("loading"); setNotFound(false); setBranch(null);
    Promise.all([fetchCustomer(customerRef, ctrl.signal), fetchNotes(customerRef, ctrl.signal)])
      .then(([c, n]) => {
        setCustomer(c); setNotes(n); setLoad("ready");
        // Branch summary is non-fatal.
        fetchBranch(c.branch.branchRef, ctrl.signal).then(setBranch).catch(() => undefined);
      })
      .catch((e) => {
        if (ctrl.signal.aborted) return;
        setNotFound(e instanceof ApiError && e.status === 404);
        setLoad("error");
      });
    return () => ctrl.abort();
  }, [customerRef]);

  return (
    <section>
      <p><Link to="/customers">← Back to customers</Link></p>
      {load === "loading" && <p role="status">Loading customer…</p>}
      {load === "error" && (
        <p role="alert" className="notice error">{notFound ? "Customer not found." : "Could not load customer."}</p>
      )}
      {load === "ready" && customer && (
        <>
          <PageHeading icon="profile" title={`${customer.firstName} ${customer.lastName}`} />
          <p className="muted">{customer.branch.name} · {customer.customerRef}</p>
          <dl className="grid">
            <div><dt>Email</dt><dd><a href={`mailto:${customer.email}`}>{customer.email}</a></dd></div>
            <div><dt>Phone</dt><dd>{customer.phone ?? "—"}</dd></div>
            <div><dt>Opening deposit</dt><dd>{formatMoney(customer.openingDeposit)}</dd></div>
            <div><dt>Status</dt><dd><span className={`badge ${customer.status.toLowerCase()}`}>{formatStatus(customer.status)}</span></dd></div>
            <div><dt>Onboarded</dt><dd>{formatDate(customer.onboardedAt)}</dd></div>
            <div><dt>Last contacted</dt><dd>{formatDate(customer.lastContactedAt)}</dd></div>
          </dl>
          {branch && (
            <div className="card">
              <h2>Branch summary</h2>
              <p>{branch.name} has {branch.customerCount} customers holding {formatMoney(branch.totalOnDeposit)} in opening deposits.</p>
            </div>
          )}
          <h2>Notes</h2>
          {notes.length === 0 ? <p>No notes recorded.</p> : (
            <ul className="notes">
              {notes.map((n) => (
                <li key={n.id}>
                  <strong>{NOTE_TYPE_LABELS[n.type]}</strong> · {formatDate(n.occurredAt)}
                  <div>{n.subject}</div>
                  {n.detail && <div className="muted">{n.detail}</div>}
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </section>
  );
}
