import { STATUS_FILTERS, formatStatus } from "../constants";
import type { CustomerStatus } from "../types";

interface Props { value: "ALL" | CustomerStatus; onChange: (v: "ALL" | CustomerStatus) => void }

export default function StatusFilter({ value, onChange }: Props) {
  return (
    <div className="filters" role="group" aria-label="Filter by status">
      {STATUS_FILTERS.map((s) => (
        <button key={s} className={s === value ? "selected" : ""} aria-pressed={s === value} onClick={() => onChange(s)}>
          {s === "ALL" ? "Everyone" : formatStatus(s)}
        </button>
      ))}
    </div>
  );
}
