import { PageHeading, type IconKind } from "../components/Illustrations";
import { useState } from "react";
import Pagination from "../components/Pagination";
import { useLoad } from "../components/useLoad";
import type { PageResponse } from "../types";

export interface Column<T> { header: string; cell: (row: T) => React.ReactNode; numeric?: boolean }

/** Generic read-only paged table used by the admin accounts / cards / loans pages. */
export default function AdminListPage<T>(props: {
  title: string; icon: IconKind; tagline?: string; noun: string; columns: Column<T>[]; rowKey: (row: T) => string;
  fetcher: (page: number, signal: AbortSignal) => Promise<PageResponse<T>>;
}) {
  const [page, setPage] = useState(0);
  const { data, status } = useLoad((s) => props.fetcher(page, s), [page, props.noun]);
  return (
    <section>
      <PageHeading icon={props.icon} title={props.title} tagline={props.tagline} />
      {data && <p className="muted">{data.totalElements} {props.noun}</p>}
      {status === "loading" && <p role="status">Loading {props.noun}…</p>}
      {status === "error" && <p role="alert" className="notice error">Could not load {props.noun}.</p>}
      {status === "ready" && data && (data.items.length === 0 ? <p>No {props.noun}.</p> : (
        <table>
          <thead><tr>{props.columns.map((c) => <th key={c.header} className={c.numeric ? "num" : undefined}>{c.header}</th>)}</tr></thead>
          <tbody>
            {data.items.map((r) => (
              <tr key={props.rowKey(r)}>{props.columns.map((c) => <td key={c.header} className={c.numeric ? "num" : undefined}>{c.cell(r)}</td>)}</tr>
            ))}
          </tbody>
        </table>
      ))}
      {data && <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />}
    </section>
  );
}
