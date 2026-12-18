import type { CustomerStatus } from "./types";

export const PAGE_SIZE = 20;
export const STATUS_FILTERS: ("ALL" | CustomerStatus)[] = ["ALL", "ONBOARDING", "ACTIVE", "DORMANT", "CLOSED"];

export const NOTE_TYPE_LABELS = {
  BRANCH_VISIT: "Branch visit", PHONE_CALL: "Phone call", EMAIL: "Email", KYC_CHECK: "KYC check",
} as const;

const money = new Intl.NumberFormat("en-GB", { style: "currency", currency: "GBP", minimumFractionDigits: 2 });
export const formatMoney = (n: number) => money.format(n);

export function formatDate(iso: string | null | undefined): string {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "—";
  return d.toLocaleDateString("en-GB", { day: "2-digit", month: "2-digit", year: "numeric" });
}

export const formatStatus = (s: string) => s.charAt(0) + s.slice(1).toLowerCase();
