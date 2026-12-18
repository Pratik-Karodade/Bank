export type CustomerStatus = "ONBOARDING" | "ACTIVE" | "DORMANT" | "CLOSED";
export type NoteType = "BRANCH_VISIT" | "PHONE_CALL" | "EMAIL" | "KYC_CHECK";
export type Region = "NORTH_WEST" | "NORTH_EAST" | "YORKSHIRE" | "MIDLANDS" | "WALES" | "SCOTLAND";

export interface CustomerSummary {
  customerRef: string; firstName: string; lastName: string; email: string;
  phone: string | null; openingDeposit: number; status: CustomerStatus;
  branchRef: string | null; branchName: string | null;
}
export interface BranchRef { branchRef: string; name: string }
export interface BranchSummary {
  branchRef: string; name: string; town: string | null; region: Region;
  sortCode: string | null; openedOn: string | null; customerCount: number; totalOnDeposit: number;
}
export interface CustomerDetail {
  customerRef: string; firstName: string; lastName: string; email: string;
  phone: string | null; openingDeposit: number; status: CustomerStatus;
  onboardedAt: string | null; lastContactedAt: string | null; branch: BranchRef;
}
export interface CustomerNote {
  id: number; type: NoteType; subject: string; detail: string | null; occurredAt: string;
}
export interface PageResponse<T> {
  items: T[]; page: number; size: number; totalElements: number; totalPages: number;
}
export interface ApiErrorBody { error: string; message?: string; fields?: Record<string, string> }
export type LoadStatus = "loading" | "ready" | "error";

export type Role = "USER" | "ADMIN";
export interface Session { username: string; role: Role; customerRef?: string; displayName: string }
export interface Account { accountNumber: string; type: "CURRENT" | "SAVINGS"; balance: number; status: string; openedAt: string }
export interface Transaction {
  id: number; type: "CREDIT" | "DEBIT"; amount: number; balanceAfter: number;
  description: string; counterparty: string | null; occurredAt: string;
}
export interface TransferRequest { fromAccount: string; toAccount: string; amount: number; reference?: string }
export interface TransferReceipt {
  transferRef: string; fromAccount: string; toAccount: string; amount: number; fromBalanceAfter: number; occurredAt: string;
}
export interface AdminAccount {
  accountNumber: string; type: string; balance: number; status: string; customerRef: string; customerName: string;
}
export interface AdminCard {
  cardRef: string; maskedNumber: string; network: string; creditLimit: number; balance: number;
  status: string; expiresOn: string; customerRef: string; customerName: string;
}
export interface AdminLoan {
  loanRef: string; product: string; principal: number; outstanding: number; interestRate: number;
  termMonths: number; status: string; startedOn: string; customerRef: string; customerName: string;
}

export interface HistoryEntry {
  id: number; accountNumber: string; type: "CREDIT" | "DEBIT"; amount: number; balanceAfter: number;
  description: string; counterparty: string | null; transferRef: string | null; occurredAt: string;
}
export interface AdminHistoryEntry {
  id: number; accountNumber: string; customerRef: string; customerName: string; type: "CREDIT" | "DEBIT";
  amount: number; description: string; counterparty: string | null; transferRef: string | null; occurredAt: string;
}
export type TxFilter = "ALL" | "CREDIT" | "DEBIT";

export interface BotAction { label: string; kind: "NAVIGATE" | "ASK" | "LIVE_AGENT"; target: string }
export interface BotReply { reply: string; actions: BotAction[] }

export interface SupportMessage { id: number; sender: "CUSTOMER" | "ADMIN" | "SYSTEM"; senderName: string; body: string; sentAt: string }
export interface CustomerThread { conversationId: number | null; status: "OPEN" | "CLOSED" | null; agent: string | null; messages: SupportMessage[] }
export interface InboxItem {
  id: number; customerRef: string; customerName: string; status: "OPEN" | "CLOSED"; assignedAdmin: string | null;
  lastMessage: string; lastSender: SupportMessage["sender"] | null; updatedAt: string; waitingForAgent: boolean;
}
export interface AdminThread {
  id: number; customerRef: string; customerName: string; status: "OPEN" | "CLOSED"; assignedAdmin: string | null; messages: SupportMessage[];
}
