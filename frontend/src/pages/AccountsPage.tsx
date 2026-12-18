import { PageHeading } from "../components/Illustrations";
import { Link } from "react-router-dom";
import { fetchMyAccounts } from "../api/bank";
import { useLoad } from "../components/useLoad";
import { formatDate, formatMoney, formatStatus } from "../constants";

export default function AccountsPage() {
  const { data, status } = useLoad((s) => fetchMyAccounts(s), []);
  return (
    <section>
      <PageHeading icon="wallet" title="My accounts" tagline="Your money, all in one happy place." />
      {status === "loading" && <p role="status">Loading accounts…</p>}
      {status === "error" && <p role="alert" className="notice error">Could not load accounts.</p>}
      {status === "ready" && data && (data.length === 0 ? <p>You have no accounts.</p> : (
        <table>
          <thead><tr><th>Account</th><th>Type</th><th>Opened</th><th>Status</th><th className="num">Balance</th><th></th></tr></thead>
          <tbody>
            {data.map((a) => (
              <tr key={a.accountNumber}>
                <td>{a.accountNumber}</td><td>{formatStatus(a.type)}</td><td>{formatDate(a.openedAt)}</td>
                <td><span className={`badge ${a.status === "ACTIVE" ? "active" : "closed"}`}>{formatStatus(a.status)}</span></td>
                <td className="num">{formatMoney(a.balance)}</td>
                <td><Link to={`/accounts/${a.accountNumber}`}>Statement</Link></td>
              </tr>
            ))}
          </tbody>
        </table>
      ))}
      <p><Link to="/transfer">Transfer money →</Link></p>
    </section>
  );
}
