import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { iamApi } from "../../api";
import type { OAuthClient, OAuthClientPayload, RotatedClientSecret } from "../../types";
import { extractApiError } from "./errorUtils";

const GRANT_OPTIONS = ["authorization_code", "refresh_token", "client_credentials"];
const AUTH_OPTIONS = ["none", "client_secret_basic", "client_secret_post"];
const COMMON_SCOPES = ["openid", "profile", "email", "phone", "address", "offline_access"];

function splitLines(value: string): string[] {
  return value
    .split(/[\n,]/)
    .map((s) => s.trim())
    .filter(Boolean);
}

export function ClientsAdminPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<"all" | "enabled" | "disabled">("all");
  const [selected, setSelected] = useState<OAuthClient>();
  const [showCreate, setShowCreate] = useState(false);
  const [editing, setEditing] = useState(false);
  const [rotatedSecret, setRotatedSecret] = useState<RotatedClientSecret | null>(null);

  const clientsQuery = useQuery({
    queryKey: ["clients", search, status],
    queryFn: () => iamApi.clients(search, status === "all" ? undefined : status === "enabled")
  });

  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ["clients"] });
    void queryClient.invalidateQueries({ queryKey: ["admin-overview"] });
  };

  const toggleEnabled = useMutation({
    mutationFn: ({ clientId, enabled }: { clientId: string; enabled: boolean }) =>
      enabled ? iamApi.enableClient(clientId) : iamApi.disableClient(clientId),
    onSuccess: (updated) => {
      toast.success(`Client ${updated.clientId} ${updated.enabled ? "enabled" : "disabled"}`);
      if (selected?.clientId === updated.clientId) setSelected(updated);
      refresh();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to update client status"))
  });

  const rotate = useMutation({
    mutationFn: (clientId: string) => iamApi.rotateClientSecret(clientId),
    onSuccess: (res) => {
      setRotatedSecret(res);
      toast.success(`Secret rotated for ${res.clientId}. Copy it now—it will not be shown again.`);
      refresh();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to rotate client secret"))
  });

  const remove = useMutation({
    mutationFn: (clientId: string) => iamApi.deleteClient(clientId),
    onSuccess: (_d, clientId) => {
      toast.success(`Client ${clientId} deleted`);
      if (selected?.clientId === clientId) setSelected(undefined);
      setRotatedSecret(null);
      refresh();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to delete client"))
  });

  return (
    <div className="stack">
      <div className="card stack">
        <div className="row">
          <div>
            <h1>OAuth2 / OIDC Clients</h1>
            <p className="muted">Register and safely configure OAuth2 clients. Stored client secrets are never exposed.</p>
          </div>
          <div className="actions">
            <span className="badge info">{clientsQuery.data?.length ?? 0} clients</span>
            <button
              className="button"
              type="button"
              onClick={() => {
                setShowCreate((v) => !v);
                setEditing(false);
              }}
            >
              {showCreate ? "Close form" : "Register client"}
            </button>
          </div>
        </div>

        <div className="notice">
          <strong>Protected client:</strong> <span className="mono">iam-react</span> must preserve public client Authorization Code + PKCE configuration and cannot be deleted or disabled.
        </div>

        {rotatedSecret && (
          <div className="notice warning stack">
            <div>
              <strong>One-time rotated secret for <span className="mono">{rotatedSecret.clientId}</span></strong> — copy and store it securely now. It cannot be retrieved again.
            </div>
            <div className="row">
              <code className="mono" style={{ wordBreak: "break-all" }}>{rotatedSecret.clientSecret}</code>
              <div className="actions">
                <button
                  className="button secondary sm"
                  type="button"
                  onClick={() => {
                    void navigator.clipboard?.writeText(rotatedSecret.clientSecret);
                    toast.success("Copied to clipboard");
                  }}
                >
                  Copy
                </button>
                <button className="button secondary sm" type="button" onClick={() => setRotatedSecret(null)}>Dismiss</button>
              </div>
            </div>
          </div>
        )}

        {showCreate && (
          <ClientForm
            mode="create"
            onSaved={(saved) => {
              setShowCreate(false);
              setSelected(saved);
              refresh();
            }}
            onCancel={() => setShowCreate(false)}
          />
        )}

        <div className="filter-bar">
          <input
            className="input"
            placeholder="Search client ID or name…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <select className="input" value={status} onChange={(e) => setStatus(e.target.value as typeof status)}>
            <option value="all">All statuses</option>
            <option value="enabled">Enabled</option>
            <option value="disabled">Disabled</option>
          </select>
        </div>

        {clientsQuery.isLoading && <p className="muted">Loading clients…</p>}
        {clientsQuery.isError && <div className="notice error">{extractApiError(clientsQuery.error, "Unable to load clients")}</div>}
        {!clientsQuery.isLoading && clientsQuery.data?.length === 0 && <p className="muted">No OAuth2 clients found.</p>}

        {clientsQuery.data && clientsQuery.data.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Client ID</th>
                  <th>Auth Method</th>
                  <th>PKCE</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {clientsQuery.data.map((row) => (
                  <tr key={row.id}>
                    <td>
                      <button
                        className="button secondary sm"
                        type="button"
                        onClick={() => {
                          setSelected(row);
                          setEditing(false);
                        }}
                      >
                        {row.clientName}
                      </button>
                    </td>
                    <td className="mono">{row.clientId}</td>
                    <td className="mono">{row.authenticationMethods.join(", ")}</td>
                    <td>{row.requireProofKey ? <span className="badge success">Required</span> : <span className="badge">Optional</span>}</td>
                    <td>
                      <div className="actions">
                        <span className={`badge ${row.enabled ? "success" : "danger"}`}>{row.enabled ? "Enabled" : "Disabled"}</span>
                        {row.protectedClient && <span className="badge warning">Protected</span>}
                      </div>
                    </td>
                    <td>
                      <div className="actions">
                        <button
                          className="button secondary sm"
                          type="button"
                          disabled={row.protectedClient}
                          onClick={() => {
                            if (window.confirm(`${row.enabled ? "Disable" : "Enable"} client ${row.clientId}?`)) {
                              toggleEnabled.mutate({ clientId: row.clientId, enabled: !row.enabled });
                            }
                          }}
                        >
                          {row.enabled ? "Disable" : "Enable"}
                        </button>
                        <button
                          className="button danger sm"
                          type="button"
                          disabled={row.protectedClient}
                          onClick={() => {
                            if (window.confirm(`Permanently delete OAuth2 client ${row.clientId}? This removes its authorizations and consents.`)) {
                              remove.mutate(row.clientId);
                            }
                          }}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {selected && (
        <div className="card stack">
          <div className="row">
            <div>
              <h2>{selected.clientName}</h2>
              <p className="muted mono">{selected.clientId} · {selected.hasSecret ? "Confidential (secret stored hashed)" : "Public client (no secret)"}</p>
            </div>
            <div className="actions">
              {selected.hasSecret && (
                <button
                  className="button secondary sm"
                  type="button"
                  disabled={rotate.isPending}
                  onClick={() => {
                    if (window.confirm(`Rotate secret for ${selected.clientId}? Existing secret will stop working immediately.`)) {
                      rotate.mutate(selected.clientId);
                    }
                  }}
                >
                  Rotate secret
                </button>
              )}
              <button className="button secondary sm" type="button" onClick={() => setEditing((v) => !v)}>
                {editing ? "Cancel edit" : "Edit config"}
              </button>
              <button className="button secondary sm" type="button" onClick={() => setSelected(undefined)}>Close</button>
            </div>
          </div>

          {editing ? (
            <ClientForm
              mode="edit"
              initial={selected}
              onSaved={(saved) => {
                setSelected(saved);
                setEditing(false);
                refresh();
              }}
              onCancel={() => setEditing(false)}
            />
          ) : (
            <div className="field-grid">
              <div className="subcard"><span className="muted">Description</span><div>{selected.description ?? "—"}</div></div>
              <div className="subcard"><span className="muted">Grant types</span><div className="mono">{selected.grantTypes.join(", ")}</div></div>
              <div className="subcard"><span className="muted">Scopes</span><div className="mono">{selected.scopes.join(", ")}</div></div>
              <div className="subcard"><span className="muted">Redirect URIs</span><div className="mono wrap-cell">{selected.redirectUris.join("\n") || "—"}</div></div>
              <div className="subcard"><span className="muted">Post-logout URIs</span><div className="mono wrap-cell">{selected.postLogoutRedirectUris.join("\n") || "—"}</div></div>
              <div className="subcard"><span className="muted">Security</span><div>PKCE: {selected.requireProofKey ? "Required" : "Optional"} · Consent: {selected.requireAuthorizationConsent ? "Required" : "Skipped"}</div></div>
              <div className="subcard"><span className="muted">Access token TTL</span><div>{selected.accessTokenTtlSeconds}s</div></div>
              <div className="subcard"><span className="muted">Refresh token TTL</span><div>{selected.refreshTokenTtlSeconds}s</div></div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

function ClientForm({
  mode,
  initial,
  onSaved,
  onCancel
}: {
  mode: "create" | "edit";
  initial?: OAuthClient;
  onSaved: (client: OAuthClient) => void;
  onCancel: () => void;
}) {
  const [clientId, setClientId] = useState(initial?.clientId ?? "");
  const [clientName, setClientName] = useState(initial?.clientName ?? "");
  const [description, setDescription] = useState(initial?.description ?? "");
  const [clientSecret, setClientSecret] = useState("");
  const [authMethods, setAuthMethods] = useState<string[]>(initial?.authenticationMethods ?? ["none"]);
  const [grantTypes, setGrantTypes] = useState<string[]>(initial?.grantTypes ?? ["authorization_code", "refresh_token"]);
  const [redirectUris, setRedirectUris] = useState((initial?.redirectUris ?? []).join("\n"));
  const [postLogoutUris, setPostLogoutUris] = useState((initial?.postLogoutRedirectUris ?? []).join("\n"));
  const [scopes, setScopes] = useState((initial?.scopes ?? ["openid", "profile", "email"]).join(" "));
  const [requireProofKey, setRequireProofKey] = useState(initial?.requireProofKey ?? true);
  const [requireConsent, setRequireConsent] = useState(initial?.requireAuthorizationConsent ?? true);
  const [accessTtl, setAccessTtl] = useState(String(initial?.accessTokenTtlSeconds ?? 300));
  const [refreshTtl, setRefreshTtl] = useState(String(initial?.refreshTokenTtlSeconds ?? 86400));
  const [error, setError] = useState("");

  const isPublic = authMethods.includes("none");

  const save = useMutation({
    mutationFn: () => {
      const payload: OAuthClientPayload = {
        clientId: mode === "create" ? clientId.trim() : undefined,
        clientName: clientName.trim(),
        description: description.trim() || undefined,
        clientSecret: !isPublic && clientSecret.trim() ? clientSecret.trim() : undefined,
        enabled: initial?.enabled ?? true,
        authenticationMethods: authMethods,
        grantTypes,
        redirectUris: splitLines(redirectUris),
        postLogoutRedirectUris: splitLines(postLogoutUris),
        scopes: scopes.split(/[\s,]+/).map((s) => s.trim()).filter(Boolean),
        requireProofKey: isPublic ? true : requireProofKey,
        requireAuthorizationConsent: requireConsent,
        accessTokenTtlSeconds: Number(accessTtl),
        refreshTokenTtlSeconds: Number(refreshTtl)
      };
      return mode === "create" ? iamApi.createClient(payload) : iamApi.updateClient(initial!.clientId, payload);
    },
    onSuccess: (saved) => {
      toast.success(mode === "create" ? `Client ${saved.clientId} registered` : `Client ${saved.clientId} updated`);
      onSaved(saved);
    },
    onError: (err) => setError(extractApiError(err, "Unable to save client"))
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    if (mode === "create" && clientId.trim().length < 3) return setError("Client ID must be at least 3 characters.");
    if (!clientName.trim()) return setError("Client name is required.");
    if (authMethods.length === 0) return setError("Select at least one authentication method.");
    if (grantTypes.length === 0) return setError("Select at least one grant type.");
    if (!isPublic && mode === "create" && clientSecret.trim().length < 12) {
      return setError("Confidential clients require an initial secret of at least 12 characters.");
    }
    save.mutate();
  };

  return (
    <form className="subcard stack" onSubmit={handleSubmit}>
      <h3>{mode === "create" ? "Register new OAuth2 client" : `Update ${initial?.clientId}`}</h3>
      {error && <div className="notice error">{error}</div>}
      <div className="field-grid">
        {mode === "create" && (
          <label className="field-label">Client ID<input className="input mono" placeholder="my-app-client" value={clientId} onChange={(e) => setClientId(e.target.value)} required /></label>
        )}
        <label className="field-label">Client name<input className="input" value={clientName} onChange={(e) => setClientName(e.target.value)} required /></label>
        <label className="field-label">Description<input className="input" value={description} onChange={(e) => setDescription(e.target.value)} /></label>
        {!isPublic && (
          <label className="field-label">
            {mode === "create" ? "Client secret (min 12 chars)" : "New client secret (leave blank to keep existing)"}
            <input className="input" type="password" value={clientSecret} onChange={(e) => setClientSecret(e.target.value)} />
          </label>
        )}
      </div>

      <div>
        <span className="field-label">Authentication methods</span>
        <div className="pill-list" style={{ marginTop: 6 }}>
          {AUTH_OPTIONS.map((method) => (
            <label className="checkbox-row mono" key={method}>
              <input
                type="checkbox"
                checked={authMethods.includes(method)}
                onChange={(e) => {
                  if (method === "none" && e.target.checked) {
                    setAuthMethods(["none"]);
                  } else if (e.target.checked) {
                    setAuthMethods((prev) => [...prev.filter((m) => m !== "none"), method]);
                  } else {
                    setAuthMethods((prev) => prev.filter((m) => m !== method));
                  }
                }}
              />
              {method}
            </label>
          ))}
        </div>
      </div>

      <div>
        <span className="field-label">Grant types</span>
        <div className="pill-list" style={{ marginTop: 6 }}>
          {GRANT_OPTIONS.map((grant) => (
            <label className="checkbox-row mono" key={grant}>
              <input
                type="checkbox"
                checked={grantTypes.includes(grant)}
                onChange={(e) =>
                  setGrantTypes((prev) => (e.target.checked ? [...prev, grant] : prev.filter((g) => g !== grant)))
                }
              />
              {grant}
            </label>
          ))}
        </div>
      </div>

      <div className="field-grid">
        <label className="field-label">
          Redirect URIs (one per line)
          <textarea className="textarea mono" value={redirectUris} onChange={(e) => setRedirectUris(e.target.value)} placeholder="http://localhost:3000/callback" />
        </label>
        <label className="field-label">
          Post-logout redirect URIs (one per line)
          <textarea className="textarea mono" value={postLogoutUris} onChange={(e) => setPostLogoutUris(e.target.value)} placeholder="http://localhost:3000/login" />
        </label>
      </div>

      <div className="field-grid">
        <label className="field-label">
          Scopes (space-separated)
          <input className="input mono" value={scopes} onChange={(e) => setScopes(e.target.value)} required />
          <span className="muted" style={{ fontWeight: 400 }}>Common: {COMMON_SCOPES.join(" ")}</span>
        </label>
        <label className="field-label">Access token TTL (seconds)<input className="input" type="number" min={60} max={86400} value={accessTtl} onChange={(e) => setAccessTtl(e.target.value)} /></label>
        <label className="field-label">Refresh token TTL (seconds)<input className="input" type="number" min={300} max={2592000} value={refreshTtl} onChange={(e) => setRefreshTtl(e.target.value)} /></label>
      </div>

      <div className="actions">
        <label className="checkbox-row">
          <input type="checkbox" checked={isPublic ? true : requireProofKey} disabled={isPublic} onChange={(e) => setRequireProofKey(e.target.checked)} />
          Require PKCE (S256)
        </label>
        <label className="checkbox-row">
          <input type="checkbox" checked={requireConsent} onChange={(e) => setRequireConsent(e.target.checked)} />
          Require authorization consent
        </label>
      </div>

      <div className="actions">
        <button className="button" type="submit" disabled={save.isPending}>{save.isPending ? "Saving…" : "Save client"}</button>
        <button className="button secondary" type="button" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}
