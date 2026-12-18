import { Link } from "react-router-dom";
import { fetchAdminAccounts, fetchAdminTransactions, fetchAdminCards, fetchAdminLoans } from "../api/bank";
import { formatDate, formatMoney, formatStatus } from "../constants";
import type { AdminHistoryEntry, AdminAccount, AdminCard, AdminLoan } from "../types";
import AdminListPage from "./AdminListPage";

const owner = (r: { customerRef: string; customerName: string }) => <Link to={`/customers/${r.customerRef}`}>{r.customerName}</Link>;
const badge = (s: string) => <span className={`badge ${s === "ACTIVE" ? "active" : s === "BLOCKED" || s === "IN_ARREARS" ? "dormant" : "closed"}`}>{formatStatus(s.replace("_", " "))}</span>;

export const AdminAccountsPage = () => (
  <AdminListPage<AdminAccount> title="All accounts" icon="wallet" tagline="A bird's-eye view of every account." noun="accounts" fetcher={fetchAdminAccounts} rowKey={(r) => r.accountNumber}
    columns={[
      { header: "Account", cell: (r) => r.accountNumber }, { header: "Type", cell: (r) => formatStatus(r.type) },
      { header: "Customer", cell: owner }, { header: "Status", cell: (r) => badge(r.status) },
      { header: "Balance", numeric: true, cell: (r) => formatMoney(r.balance) },
    ]} />
);

export const AdminCardsPage = () => (
  <AdminListPage<AdminCard> title="All credit cards" icon="card" tagline="Cards in customers' pockets." noun="cards" fetcher={fetchAdminCards} rowKey={(r) => r.cardRef}
    columns={[
      { header: "Card", cell: (r) => r.maskedNumber }, { header: "Network", cell: (r) => formatStatus(r.network) },
      { header: "Customer", cell: owner }, { header: "Expires", cell: (r) => formatDate(r.expiresOn) },
      { header: "Status", cell: (r) => badge(r.status) },
      { header: "Balance", numeric: true, cell: (r) => formatMoney(r.balance) },
      { header: "Limit", numeric: true, cell: (r) => formatMoney(r.creditLimit) },
    ]} />
);

export const AdminLoansPage = () => (
  <AdminListPage<AdminLoan> title="All loans" icon="loan" tagline="Helping customers build their dreams." noun="loans" fetcher={fetchAdminLoans} rowKey={(r) => r.loanRef}
    columns={[
      { header: "Loan", cell: (r) => r.loanRef }, { header: "Product", cell: (r) => formatStatus(r.product) },
      { header: "Customer", cell: owner }, { header: "Status", cell: (r) => badge(r.status) },
      { header: "Rate", numeric: true, cell: (r) => `${r.interestRate.toFixed(2)}%` },
      { header: "Term", numeric: true, cell: (r) => `${r.termMonths} mo` },
      { header: "Principal", numeric: true, cell: (r) => formatMoney(r.principal) },
      { header: "Outstanding", numeric: true, cell: (r) => formatMoney(r.outstanding) },
    ]} />
);

export const AdminTransactionsPage = () => (
  <AdminListPage<AdminHistoryEntry> title="All transactions" icon="history" tagline="Every credit and debit across the bank, newest first." noun="transactions"
    fetcher={fetchAdminTransactions} rowKey={(r) => String(r.id)}
    columns={[
      { header: "Date", cell: (r) => formatDate(r.occurredAt) }, { header: "Account", cell: (r) => r.accountNumber },
      { header: "Customer", cell: owner }, { header: "Description", cell: (r) => r.description },
      { header: "Type", cell: (r) => <span className={`badge ${r.type === "CREDIT" ? "active" : "dormant"}`}>{formatStatus(r.type)}</span> },
      { header: "Amount", numeric: true, cell: (r) => (r.type === "CREDIT" ? "+" : "−") + formatMoney(r.amount) },
    ]} />
);
