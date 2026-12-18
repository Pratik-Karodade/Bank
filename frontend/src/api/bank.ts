import type {
  Account, AdminAccount, AdminHistoryEntry, AdminThread, BotReply, CustomerThread, HistoryEntry, InboxItem, SupportMessage, TxFilter, AdminCard, AdminLoan, ApiErrorBody, BranchSummary, CustomerDetail, CustomerNote,
  CustomerStatus, CustomerSummary, PageResponse, Role, Session, Transaction, TransferReceipt, TransferRequest,
} from "../types";

const BASE_URL = "/api";

export class ApiError extends Error {
  constructor(public status: number, public body: ApiErrorBody | null, message: string) {
    super(message);
  }
}

function csrfToken(): string {
  const m = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
  return m ? decodeURIComponent(m[1]) : "";
}

/** The only module that calls fetch. Session cookie is sent automatically; writes echo the CSRF cookie. */
async function request<T>(path: string, signal?: AbortSignal, init?: { method: string; body?: unknown }): Promise<T> {
  const headers: Record<string, string> = { Accept: "application/json" };
  if (init) {
    headers["Content-Type"] = "application/json";
    headers["X-XSRF-TOKEN"] = csrfToken();
  }
  const res = await fetch(`${BASE_URL}${path}`, {
    signal, headers, method: init?.method, credentials: "same-origin",
    body: init?.body === undefined ? undefined : JSON.stringify(init.body),
  });
  if (!res.ok) {
    let body: ApiErrorBody | null = null;
    try { body = (await res.json()) as ApiErrorBody; } catch { /* not JSON */ }
    throw new ApiError(res.status, body, body?.message ?? `Request failed (${res.status})`);
  }
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T);
}

export const login = (username: string, password: string, role: Role) =>
  request<Session>("/auth/login", undefined, { method: "POST", body: { username, password, role } });
export const logout = () => request<void>("/auth/logout", undefined, { method: "POST" });
export const fetchSession = (signal?: AbortSignal) => request<Session>("/auth/me", signal);

export const fetchMyAccounts = (signal?: AbortSignal) => request<Account[]>("/me/accounts", signal);
export function fetchStatement(account: string, page: number, from: string, to: string, signal?: AbortSignal) {
  const p = new URLSearchParams({ page: String(page), size: "20" });
  if (from) p.set("from", from);
  if (to) p.set("to", to);
  return request<PageResponse<Transaction>>(`/me/accounts/${encodeURIComponent(account)}/transactions?${p}`, signal);
}
export const transfer = (body: TransferRequest) =>
  request<TransferReceipt>("/me/transfers", undefined, { method: "POST", body });

const paged = (page: number) => `?page=${page}&size=20`;
export const fetchAdminAccounts = (page: number, signal?: AbortSignal) =>
  request<PageResponse<AdminAccount>>(`/admin/accounts${paged(page)}`, signal);
export const fetchAdminCards = (page: number, signal?: AbortSignal) =>
  request<PageResponse<AdminCard>>(`/admin/cards${paged(page)}`, signal);
export const fetchAdminLoans = (page: number, signal?: AbortSignal) =>
  request<PageResponse<AdminLoan>>(`/admin/loans${paged(page)}`, signal);

export function fetchCustomers(page: number, size: number, status: "ALL" | CustomerStatus, signal?: AbortSignal) {
  const p = new URLSearchParams({ page: String(page), size: String(size) });
  if (status !== "ALL") p.set("status", status);
  return request<PageResponse<CustomerSummary>>(`/customers?${p}`, signal);
}
export const searchCustomers = (q: string, signal?: AbortSignal) =>
  request<CustomerSummary[]>(`/customers/search?q=${encodeURIComponent(q)}`, signal);
export const fetchCustomer = (ref: string, signal?: AbortSignal) =>
  request<CustomerDetail>(`/customers/${encodeURIComponent(ref)}`, signal);
export const fetchNotes = (ref: string, signal?: AbortSignal) =>
  request<CustomerNote[]>(`/customers/${encodeURIComponent(ref)}/notes`, signal);
export const fetchBranch = (ref: string, signal?: AbortSignal) =>
  request<BranchSummary>(`/branches/${encodeURIComponent(ref)}`, signal);

function dateRange(p: URLSearchParams, type: TxFilter, from: string, to: string) {
  if (type !== "ALL") p.set("type", type);
  if (from) p.set("from", from);
  if (to) p.set("to", to);
}
export function fetchHistory(page: number, type: TxFilter, from: string, to: string, signal?: AbortSignal) {
  const p = new URLSearchParams({ page: String(page), size: "20" });
  dateRange(p, type, from, to);
  return request<PageResponse<HistoryEntry>>(`/me/transactions?${p}`, signal);
}
export function fetchAdminTransactions(page: number, signal?: AbortSignal) {
  return request<PageResponse<AdminHistoryEntry>>(`/admin/transactions${paged(page)}`, signal);
}

export const askChatbot = (message: string) => request<BotReply>("/me/chatbot", undefined, { method: "POST", body: { message } });

export const fetchMySupport = (after: number, signal?: AbortSignal) => request<CustomerThread>(`/me/support?after=${after}`, signal);
export const sendSupportMessage = (body: string) => request<SupportMessage>("/me/support/messages", undefined, { method: "POST", body: { body } });
export const closeMySupport = () => request<void>("/me/support/close", undefined, { method: "POST" });

export const fetchInbox = (status: "OPEN" | "CLOSED" | "ALL", signal?: AbortSignal) =>
  request<InboxItem[]>(`/admin/support/conversations${status === "ALL" ? "" : `?status=${status}`}`, signal);
export const fetchAdminThread = (id: number, after: number, signal?: AbortSignal) =>
  request<AdminThread>(`/admin/support/conversations/${id}?after=${after}`, signal);
export const adminReply = (id: number, body: string) =>
  request<SupportMessage>(`/admin/support/conversations/${id}/messages`, undefined, { method: "POST", body: { body } });
export const adminCloseChat = (id: number) => request<void>(`/admin/support/conversations/${id}/close`, undefined, { method: "POST" });
