import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { iamApi } from "../../api";
import type { AuditLogEntry } from "../../types";
import { extractApiError } from "./errorUtils";

export function AuditLogsPage() {
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [targetType, setTargetType] = useState("");
  const [outcome, setOutcome] = useState("");
  const [actor, setActor] = useState("");
  const [expandedId, setExpandedId] = useState<string>();

  const query = useQuery({
    queryKey: ["audit-logs", page, search, targetType, outcome, actor],
    queryFn: () =>
      iamApi.auditLogs({
        page,
        size: 15,
        search: search || undefined,
        targetType: targetType || undefined,
        outcome: outcome || undefined,
        actor: actor || undefined
      })
  });

  return (
    <div className="card stack">
      <div className="row">
        <div>
          <h1>Audit Logs</h1>
          <p className="muted">Immutable security and administrative event history. Modification and deletion are disabled by design.</p>
        </div>
        <span className="badge info">{query.data?.page.totalElements ?? 0} events</span>
      </div>

      <div className="filter-bar">
        <input
          className="input"
          placeholder="Search action, target, metadata…"
          value={search}
          onChange={(e) => {
            setPage(0);
            setSearch(e.target.value);
          }}
        />
        <input
          className="input"
          placeholder="Actor username or ID"
          value={actor}
          onChange={(e) => {
            setPage(0);
            setActor(e.target.value);
          }}
        />
        <select
          className="input"
          value={targetType}
          onChange={(e) => {
            setPage(0);
            setTargetType(e.target.value);
          }}
        >
          <option value="">All targets</option>
          <option value="USER">USER</option>
          <option value="ROLE">ROLE</option>
          <option value="PERMISSION">PERMISSION</option>
          <option value="OAUTH_CLIENT">OAUTH_CLIENT</option>
          <option value="SETTING">SETTING</option>
        </select>
        <select
          className="input"
          value={outcome}
          onChange={(e) => {
            setPage(0);
            setOutcome(e.target.value);
          }}
        >
          <option value="">All outcomes</option>
          <option value="SUCCESS">SUCCESS</option>
          <option value="FAILURE">FAILURE</option>
          <option value="DENIED">DENIED</option>
        </select>
      </div>

      {query.isLoading && <p className="muted">Loading audit logs…</p>}
      {query.isError && <div className="notice error">{extractApiError(query.error, "Unable to load audit logs")}</div>}
      {!query.isLoading && query.data?.content.length === 0 && <p className="muted">No audit events match your filters.</p>}

      {query.data && query.data.content.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Actor</th>
                <th>Action</th>
                <th>Target</th>
                <th>Outcome</th>
                <th>IP</th>
                <th>Metadata</th>
              </tr>
            </thead>
            <tbody>
              {query.data.content.map((entry: AuditLogEntry) => (
                <tr key={entry.id}>
                  <td>{new Date(entry.occurredAt).toLocaleString()}</td>
                  <td>{entry.actorUsername ?? entry.actorId}</td>
                  <td className="mono">{entry.action}</td>
                  <td className="wrap-cell">
                    <span className="badge info">{entry.targetType}</span>{" "}
                    <span className="mono">{entry.targetName ?? entry.targetId ?? "—"}</span>
                  </td>
                  <td>
                    <span className={`badge ${entry.outcome === "SUCCESS" ? "success" : entry.outcome === "DENIED" ? "warning" : "danger"}`}>
                      {entry.outcome}
                    </span>
                  </td>
                  <td className="mono">{entry.ipAddress ?? "—"}</td>
                  <td>
                    {entry.metadata ? (
                      <button
                        className="button secondary sm"
                        type="button"
                        onClick={() => setExpandedId((prev) => (prev === entry.id ? undefined : entry.id))}
                      >
                        {expandedId === entry.id ? "Hide" : "View"}
                      </button>
                    ) : (
                      <span className="muted">—</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {expandedId && (
        <div className="subcard">
          <strong>Event metadata</strong>
          <pre className="mono" style={{ whiteSpace: "pre-wrap", marginTop: 8 }}>
            {query.data?.content.find((e) => e.id === expandedId)?.metadata}
          </pre>
        </div>
      )}

      <div className="row">
        <button className="button secondary sm" type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
        <span className="muted">Page {page + 1} of {Math.max(query.data?.page.totalPages ?? 1, 1)}</span>
        <button
          className="button secondary sm"
          type="button"
          disabled={!query.data || query.data.page.totalPages <= page + 1}
          onClick={() => setPage(page + 1)}
        >
          Next
        </button>
      </div>
    </div>
  );
}
