import { Logo } from "./components/Illustrations";
import { BrowserRouter, Link, Navigate, NavLink, Route, Routes } from "react-router-dom";
import { AuthProvider, useAuth } from "./auth/AuthContext";
import RequireRole, { homeFor } from "./auth/RequireRole";
import ChatWidget from "./components/ChatWidget";
import AccountsPage from "./pages/AccountsPage";
import { AdminAccountsPage, AdminCardsPage, AdminLoansPage, AdminTransactionsPage } from "./pages/AdminPages";
import CustomerDetailPage from "./pages/CustomerDetailPage";
import CustomersPage from "./pages/CustomersPage";
import AdminSupportPage from "./pages/AdminSupportPage";
import HistoryPage from "./pages/HistoryPage";
import LoginPage from "./pages/LoginPage";
import StatementPage from "./pages/StatementPage";
import TransferPage from "./pages/TransferPage";

function Header() {
  const { session, logout } = useAuth();
  return (
    <header className="app-header">
      <Link to="/" className="brand"><Logo />Calderbridge Bank</Link>
      {session?.role === "USER" && <nav><NavLink to="/accounts">Accounts</NavLink><NavLink to="/transfer">Transfer</NavLink><NavLink to="/history">History</NavLink></nav>}
      {session?.role === "ADMIN" && (
        <nav>
          <NavLink to="/admin/accounts">Accounts</NavLink><NavLink to="/admin/cards">Credit cards</NavLink>
          <NavLink to="/admin/loans">Loans</NavLink><NavLink to="/admin/transactions">Transactions</NavLink><NavLink to="/admin/support">Support chat</NavLink><NavLink to="/customers">Customers</NavLink>
        </nav>
      )}
      {session && (
        <span className="session">
          {session.displayName} ({session.role === "ADMIN" ? "admin" : "customer"})
          <button type="button" onClick={() => void logout()}>Sign out</button>
        </span>
      )}
    </header>
  );
}

function CustomerChat() {
  const { session } = useAuth();
  return session?.role === "USER" ? <ChatWidget /> : null;
}

function Home() {
  const { session, loading } = useAuth();
  if (loading) return <p role="status">Loading…</p>;
  return <Navigate to={session ? homeFor(session.role) : "/login"} replace />;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Header />
        <main>
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/accounts" element={<RequireRole role="USER"><AccountsPage /></RequireRole>} />
            <Route path="/accounts/:accountNumber" element={<RequireRole role="USER"><StatementPage /></RequireRole>} />
            <Route path="/transfer" element={<RequireRole role="USER"><TransferPage /></RequireRole>} />
            <Route path="/history" element={<RequireRole role="USER"><HistoryPage /></RequireRole>} />
            <Route path="/admin/transactions" element={<RequireRole role="ADMIN"><AdminTransactionsPage /></RequireRole>} />
            <Route path="/admin/support" element={<RequireRole role="ADMIN"><AdminSupportPage /></RequireRole>} />
            <Route path="/admin/accounts" element={<RequireRole role="ADMIN"><AdminAccountsPage /></RequireRole>} />
            <Route path="/admin/cards" element={<RequireRole role="ADMIN"><AdminCardsPage /></RequireRole>} />
            <Route path="/admin/loans" element={<RequireRole role="ADMIN"><AdminLoansPage /></RequireRole>} />
            <Route path="/customers" element={<RequireRole role="ADMIN"><CustomersPage /></RequireRole>} />
            <Route path="/customers/:customerRef" element={<RequireRole role="ADMIN"><CustomerDetailPage /></RequireRole>} />
            <Route path="*" element={<Home />} />
          </Routes>
        </main>
        <CustomerChat />
      </AuthProvider>
    </BrowserRouter>
  );
}
