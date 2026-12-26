import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { iamApi } from "../../api";
import type { AdminSecuritySession, LoginAttempt, Permission, Role, User } from "../../types";
import { extractApiError } from "./errorUtils";

type Tab = "overview" | "roles" | "permissions" | "sessions" | "history" | "security";

const PASSWORD_POLICY = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{12,128}$/;

export function UsersAdminPage() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<"all" | "active" | "disabled">("all");
  const [selectedUuid, setSelectedUuid] = useState<string>();
  const [activeTab, setActiveTab] = useState<Tab>("overview");
  const [showCreate, setShowCreate] = useState(false);

  const usersQuery = useQuery({
    queryKey: ["users", page, search, status],
    queryFn: () => iamApi.users(page, 10, search, status === "all" ? undefined : status === "active")
  });

  const allRolesQuery = useQuery({
    queryKey: ["roles-all"],
    queryFn: () => iamApi.roles(0, 100)
  });

  const allPermissionsQuery = useQuery({
    queryKey: ["permissions-all"],
    queryFn: () => iamApi.permissions(0, 100)
  });

  const refreshUsers = () => {
    void queryClient.invalidateQueries({ queryKey: ["users"] });
    if (selectedUuid) {
      void queryClient.invalidateQueries({ queryKey: ["user", selectedUuid] });
      void queryClient.invalidateQueries({ queryKey: ["user-authorities", selectedUuid] });
      void queryClient.invalidateQueries({ queryKey: ["admin-user-security", selectedUuid] });
      void queryClient.invalidateQueries({ queryKey: ["admin-sessions", selectedUuid] });
    }
  };

  const statusAction = useMutation({
    mutationFn: ({ uuid, op }: { uuid: string; op: "enable" | "disable" | "lock" | "unlock" | "delete" }) => {
      if (op === "enable") return iamApi.activateUser(uuid);
      if (op === "disable") return iamApi.deactivateUser(uuid);
      if (op === "lock") return iamApi.lockUser(uuid);
      if (op === "unlock") return iamApi.unlockUser(uuid);
      return iamApi.deleteUser(uuid);
    },
    onSuccess: (_data, vars) => {
      toast.success(`User ${vars.op}d`);
      if (vars.op === "delete" && vars.uuid === selectedUuid) setSelectedUuid(undefined);
      refreshUsers();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to update user"))
  });

  return (
    <div className="stack">
      <div className="card stack">
        <div className="row">
          <div>
            <h1>Users</h1>
            <p className="muted">Manage user accounts, role and permission assignments, sessions, login history, and security.</p>
          </div>
          <div className="actions">
            <span className="badge info">{usersQuery.data?.page.totalElements ?? 0} total</span>
            <button className="button" type="button" onClick={() => setShowCreate((v) => !v)}>
              {showCreate ? "Close form" : "Create user"}
            </button>
          </div>
        </div>

        {showCreate && (
          <CreateUserForm
            roles={allRolesQuery.data?.content ?? []}
            onCreated={() => {
              setShowCreate(false);
              refreshUsers();
            }}
          />
        )}

        <div className="filter-bar">
          <input
            className="input"
            placeholder="Search username, email, name…"
            value={search}
            onChange={(e) => {
              setPage(0);
              setSearch(e.target.value);
            }}
          />
          <select
            className="input"
            aria-label="Account status filter"
            value={status}
            onChange={(e) => {
              setPage(0);
              setStatus(e.target.value as typeof status);
            }}
          >
            <option value="all">All statuses</option>
            <option value="active">Active</option>
            <option value="disabled">Disabled</option>
          </select>
        </div>

        {usersQuery.isLoading && <p className="muted">Loading users…</p>}
        {usersQuery.isError && <div className="notice error">{extractApiError(usersQuery.error, "Unable to load users.")}</div>}
        {!usersQuery.isLoading && !usersQuery.isError && usersQuery.data?.content.length === 0 && (
          <p className="muted">No users match your current filters.</p>
        )}

        {usersQuery.data && usersQuery.data.content.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Username</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Status</th>
                  <th>Roles</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {usersQuery.data.content.map((row: User) => (
                  <tr key={row.uuid}>
                    <td>
                      <button
                        className="button secondary sm"
                        type="button"
                        onClick={() => {
                          setSelectedUuid(row.uuid);
                          setActiveTab("overview");
                        }}
                      >
                        {row.username}
                      </button>
                    </td>
                    <td>{row.name}</td>
                    <td>{row.email}</td>
                    <td>
                      <div className="actions">
                        <span className={`badge ${row.enabled ? "success" : "danger"}`}>
                          {row.enabled ? "Active" : "Disabled"}
                        </span>
                        {row.locked && <span className="badge warning">Locked</span>}
                      </div>
                    </td>
                    <td>
                      <div className="pill-list">
                        {(row.roles ?? []).length === 0 ? (
                          <span className="muted">None</span>
                        ) : (
                          row.roles.map((r) => (
                            <span className="badge info" key={r.uuid}>{r.name}</span>
                          ))
                        )}
                      </div>
                    </td>
                    <td>
                      <div className="actions">
                        <button
                          className="button secondary sm"
                          type="button"
                          onClick={() => {
                            if (window.confirm(`${row.enabled ? "Disable" : "Enable"} ${row.username}?`)) {
                              statusAction.mutate({ uuid: row.uuid, op: row.enabled ? "disable" : "enable" });
                            }
                          }}
                        >
                          {row.enabled ? "Disable" : "Enable"}
                        </button>
                        <button
                          className="button danger sm"
                          type="button"
                          onClick={() => {
                            if (window.confirm(`Delete user ${row.username}? This action soft-deletes the account.`)) {
                              statusAction.mutate({ uuid: row.uuid, op: "delete" });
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

        <div className="row">
          <button className="button secondary sm" type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </button>
          <span className="muted">
            Page {page + 1} of {Math.max(usersQuery.data?.page.totalPages ?? 1, 1)}
          </span>
          <button
            className="button secondary sm"
            type="button"
            disabled={!usersQuery.data || usersQuery.data.page.totalPages <= page + 1}
            onClick={() => setPage(page + 1)}
          >
            Next
          </button>
        </div>
      </div>

      {selectedUuid && (
        <UserDetailPanel
          userUuid={selectedUuid}
          tab={activeTab}
          setTab={setActiveTab}
          allRoles={allRolesQuery.data?.content ?? []}
          allPermissions={allPermissionsQuery.data?.content ?? []}
          onClose={() => setSelectedUuid(undefined)}
          onChanged={refreshUsers}
        />
      )}
    </div>
  );
}

function CreateUserForm({ roles, onCreated }: { roles: Role[]; onCreated: () => void }) {
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [givenName, setGivenName] = useState("");
  const [familyName, setFamilyName] = useState("");
  const [password, setPassword] = useState("");
  const [selectedRoleUuids, setSelectedRoleUuids] = useState<string[]>([]);
  const [error, setError] = useState("");

  const create = useMutation({
    mutationFn: () =>
      iamApi.createUser({
        username: username.trim(),
        email: email.trim(),
        givenName: givenName.trim(),
        familyName: familyName.trim(),
        password,
        locale: "en",
        roleUuids: selectedRoleUuids
      }),
    onSuccess: () => {
      toast.success("User created");
      onCreated();
    },
    onError: (err) => setError(extractApiError(err, "Unable to create user"))
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    if (username.trim().length < 3) return setError("Username must be at least 3 characters.");
    if (!email.includes("@")) return setError("Please enter a valid email address.");
    if (!givenName.trim() || !familyName.trim()) return setError("Given and family names are required.");
    if (!PASSWORD_POLICY.test(password)) {
      return setError("Password must be 12-128 chars with uppercase, lowercase, digit, and symbol.");
    }
    create.mutate();
  };

  return (
    <form className="subcard stack" onSubmit={handleSubmit}>
      <h3>Create new user</h3>
      {error && <div className="notice error">{error}</div>}
      <div className="field-grid">
        <label className="field-label">Username<input className="input" value={username} onChange={(e) => setUsername(e.target.value)} required /></label>
        <label className="field-label">Email<input className="input" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required /></label>
        <label className="field-label">Given name<input className="input" value={givenName} onChange={(e) => setGivenName(e.target.value)} required /></label>
        <label className="field-label">Family name<input className="input" value={familyName} onChange={(e) => setFamilyName(e.target.value)} required /></label>
        <label className="field-label">Temporary password<input className="input" type="password" value={password} onChange={(e) => setPassword(e.target.value)} required /></label>
      </div>
      <div>
        <div className="field-label">Initial roles</div>
        <div className="pill-list" style={{ marginTop: 6 }}>
          {roles.filter((r) => r.active).map((role) => (
            <label className="checkbox-row" key={role.uuid}>
              <input
                type="checkbox"
                checked={selectedRoleUuids.includes(role.uuid)}
                onChange={(e) =>
                  setSelectedRoleUuids((prev) =>
                    e.target.checked ? [...prev, role.uuid] : prev.filter((id) => id !== role.uuid)
                  )
                }
              />
              {role.name}
            </label>
          ))}
        </div>
      </div>
      <div className="actions">
        <button className="button" type="submit" disabled={create.isPending}>
          {create.isPending ? "Creating…" : "Create user"}
        </button>
      </div>
    </form>
  );
}

function UserDetailPanel({
  userUuid,
  tab,
  setTab,
  allRoles,
  allPermissions,
  onClose,
  onChanged
}: {
  userUuid: string;
  tab: Tab;
  setTab: (t: Tab) => void;
  allRoles: Role[];
  allPermissions: Permission[];
  onClose: () => void;
  onChanged: () => void;
}) {
  const userQuery = useQuery({ queryKey: ["user", userUuid], queryFn: () => iamApi.user(userUuid) });
  const authoritiesQuery = useQuery({
    queryKey: ["user-authorities", userUuid],
    queryFn: () => iamApi.userAuthorities(userUuid)
  });

  const tabs: Array<[Tab, string]> = [
    ["overview", "Overview"],
    ["roles", "Roles"],
    ["permissions", "Permissions"],
    ["sessions", "Sessions"],
    ["history", "Login History"],
    ["security", "Account Security"]
  ];

  return (
    <div className="card stack">
      <div className="row">
        <div>
          <h2>{userQuery.data?.username ?? "User details"}</h2>
          <p className="muted">{userQuery.data?.email}</p>
        </div>
        <button className="button secondary sm" type="button" onClick={onClose}>Close</button>
      </div>

      <div className="tabs">
        {tabs.map(([id, label]) => (
          <button
            key={id}
            type="button"
            className={`tab-btn ${tab === id ? "active" : ""}`}
            onClick={() => setTab(id)}
          >
            {label}
          </button>
        ))}
      </div>

      {tab === "overview" && (
        userQuery.isLoading ? <p className="muted">Loading user…</p> :
        userQuery.isError ? <div className="notice error">{extractApiError(userQuery.error)}</div> :
        userQuery.data && (
          <div className="field-grid">
            <div><span className="muted">Full name</span><div><strong>{userQuery.data.name}</strong></div></div>
            <div><span className="muted">Locale</span><div><strong>{userQuery.data.locale}</strong></div></div>
            <div><span className="muted">Email verified</span><div><strong>{userQuery.data.emailVerified ? "Yes" : "No"}</strong></div></div>
            <div><span className="muted">Account status</span><div><strong>{userQuery.data.enabled ? "Active" : "Disabled"}</strong></div></div>
            <div><span className="muted">Created</span><div><strong>{userQuery.data.createdAt ? new Date(userQuery.data.createdAt).toLocaleString() : "—"}</strong></div></div>
            <div><span className="muted">Updated</span><div><strong>{userQuery.data.updatedAt ? new Date(userQuery.data.updatedAt).toLocaleString() : "—"}</strong></div></div>
          </div>
        )
      )}

      {tab === "roles" && (
        <UserRolesTab
          userUuid={userUuid}
          allRoles={allRoles}
          assigned={authoritiesQuery.data?.roleGrants ?? []}
          loading={authoritiesQuery.isLoading}
          onChanged={onChanged}
        />
      )}

      {tab === "permissions" && (
        <UserPermissionsTab
          userUuid={userUuid}
          allPermissions={allPermissions}
          roleDerived={authoritiesQuery.data?.roleDerivedPermissions ?? []}
          direct={authoritiesQuery.data?.directPermissions ?? []}
          effective={authoritiesQuery.data?.permissions ?? []}
          loading={authoritiesQuery.isLoading}
          onChanged={onChanged}
        />
      )}

      {tab === "sessions" && <UserSessionsTab userUuid={userUuid} onChanged={onChanged} />}
      {tab === "history" && <UserLoginHistoryTab userUuid={userUuid} />}
      {tab === "security" && <UserSecurityTab userUuid={userUuid} onChanged={onChanged} />}
    </div>
  );
}

function UserRolesTab({
  userUuid,
  allRoles,
  assigned,
  loading,
  onChanged
}: {
  userUuid: string;
  allRoles: Role[];
  assigned: Array<{ uuid: string; name: string; expiresAt?: string | null }>;
  loading: boolean;
  onChanged: () => void;
}) {
  const [roleUuid, setRoleUuid] = useState("");
  const [reason, setReason] = useState("");

  const available = allRoles.filter((r) => r.active && !assigned.some((a) => a.uuid === r.uuid));

  const assign = useMutation({
    mutationFn: () => iamApi.assignUserRoles(userUuid, [roleUuid], reason.trim() || undefined),
    onSuccess: () => {
      toast.success("Role assigned");
      setRoleUuid("");
      setReason("");
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to assign role"))
  });

  const revoke = useMutation({
    mutationFn: (id: string) => iamApi.revokeUserRole(userUuid, id, "Revoked by administrator"),
    onSuccess: () => {
      toast.success("Role revoked");
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to revoke role"))
  });

  if (loading) return <p className="muted">Loading assigned roles…</p>;

  return (
    <div className="stack">
      <div className="subcard stack">
        <h3>Assign role</h3>
        <div className="filter-bar">
          <select className="input" value={roleUuid} onChange={(e) => setRoleUuid(e.target.value)}>
            <option value="">Select active role…</option>
            {available.map((r) => (
              <option key={r.uuid} value={r.uuid}>{r.name}</option>
            ))}
          </select>
          <input
            className="input"
            placeholder="Reason (optional)"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
          <button
            className="button sm"
            type="button"
            disabled={!roleUuid || assign.isPending}
            onClick={() => assign.mutate()}
          >
            Assign role
          </button>
        </div>
        <p className="muted">Server-side authorization prevents non-ADMIN actors from assigning privileged or system roles.</p>
      </div>

      {assigned.length === 0 ? (
        <p className="muted">No roles assigned to this user.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Role</th><th>Expires</th><th>Action</th></tr></thead>
            <tbody>
              {assigned.map((role) => (
                <tr key={role.uuid}>
                  <td><span className="badge info">{role.name}</span></td>
                  <td>{role.expiresAt ? new Date(role.expiresAt).toLocaleString() : "Never"}</td>
                  <td>
                    <button
                      className="button danger sm"
                      type="button"
                      disabled={revoke.isPending}
                      onClick={() => {
                        if (window.confirm(`Remove role ${role.name} from this user?`)) {
                          revoke.mutate(role.uuid);
                        }
                      }}
                    >
                      Remove
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function UserPermissionsTab({
  userUuid,
  allPermissions,
  roleDerived,
  direct,
  effective,
  loading,
  onChanged
}: {
  userUuid: string;
  allPermissions: Permission[];
  roleDerived: string[];
  direct: Array<{ uuid: string; name: string; effect: "GRANT" | "DENY"; expiresAt?: string | null }>;
  effective: string[];
  loading: boolean;
  onChanged: () => void;
}) {
  const [permissionUuid, setPermissionUuid] = useState("");
  const [effect, setEffect] = useState<"GRANT" | "DENY">("GRANT");
  const [reason, setReason] = useState("");

  const assign = useMutation({
    mutationFn: () => iamApi.assignUserPermissions(userUuid, [permissionUuid], effect, reason.trim() || undefined),
    onSuccess: () => {
      toast.success(`Direct ${effect} assigned`);
      setPermissionUuid("");
      setReason("");
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to assign permission"))
  });

  const revoke = useMutation({
    mutationFn: (item: { uuid: string; effect: "GRANT" | "DENY" }) =>
      iamApi.revokeUserPermission(userUuid, item.uuid, item.effect, "Revoked by administrator"),
    onSuccess: () => {
      toast.success("Direct permission removed");
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to remove permission"))
  });

  if (loading) return <p className="muted">Loading permissions…</p>;

  return (
    <div className="stack">
      <div className="subcard stack">
        <h3>Assign direct permission</h3>
        <div className="filter-bar">
          <select className="input" value={permissionUuid} onChange={(e) => setPermissionUuid(e.target.value)}>
            <option value="">Select active permission…</option>
            {allPermissions.filter((p) => p.active).map((p) => (
              <option key={p.uuid} value={p.uuid}>{p.name}</option>
            ))}
          </select>
          <select className="input" value={effect} onChange={(e) => setEffect(e.target.value as "GRANT" | "DENY")}>
            <option value="GRANT">GRANT</option>
            <option value="DENY">DENY (override)</option>
          </select>
          <input className="input" placeholder="Reason (optional)" value={reason} onChange={(e) => setReason(e.target.value)} />
          <button className="button sm" type="button" disabled={!permissionUuid || assign.isPending} onClick={() => assign.mutate()}>
            Assign
          </button>
        </div>
      </div>

      <div className="subcard stack">
        <h3>Directly assigned permissions ({direct.length})</h3>
        {direct.length === 0 ? (
          <p className="muted">No direct permission overrides assigned.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead><tr><th>Permission</th><th>Effect</th><th>Expires</th><th>Action</th></tr></thead>
              <tbody>
                {direct.map((item) => (
                  <tr key={`${item.uuid}-${item.effect}`}>
                    <td className="mono">{item.name}</td>
                    <td><span className={`badge ${item.effect === "GRANT" ? "success" : "danger"}`}>{item.effect}</span></td>
                    <td>{item.expiresAt ? new Date(item.expiresAt).toLocaleString() : "Never"}</td>
                    <td>
                      <button
                        className="button danger sm"
                        type="button"
                        onClick={() => {
                          if (window.confirm(`Remove direct ${item.effect} for ${item.name}?`)) {
                            revoke.mutate({ uuid: item.uuid, effect: item.effect });
                          }
                        }}
                      >
                        Remove
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="field-grid">
        <div className="subcard stack">
          <h3>Role-derived permissions ({roleDerived.length})</h3>
          {roleDerived.length === 0 ? <p className="muted">None from assigned roles.</p> : (
            <div className="pill-list">
              {roleDerived.map((name) => <span className="badge info mono" key={name}>{name}</span>)}
            </div>
          )}
        </div>
        <div className="subcard stack">
          <h3>Effective permissions ({effective.length})</h3>
          {effective.length === 0 ? <p className="muted">No effective permissions.</p> : (
            <div className="pill-list">
              {effective.map((name) => <span className="badge success mono" key={name}>{name}</span>)}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

function UserSessionsTab({ userUuid, onChanged }: { userUuid: string; onChanged: () => void }) {
  const [statusFilter, setStatusFilter] = useState<"ALL" | "ACTIVE" | "REVOKED" | "EXPIRED">("ALL");
  const queryClient = useQueryClient();
  const sessionsQuery = useQuery({
    queryKey: ["admin-sessions", userUuid, statusFilter],
    queryFn: () => iamApi.adminSessions(userUuid, statusFilter)
  });

  const revokeOne = useMutation({
    mutationFn: (sessionId: string) => iamApi.adminRevokeSession(userUuid, sessionId),
    onSuccess: () => {
      toast.success("Session revoked");
      void queryClient.invalidateQueries({ queryKey: ["admin-sessions", userUuid] });
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to revoke session"))
  });

  const revokeAll = useMutation({
    mutationFn: () => iamApi.adminRevokeAllSessions(userUuid),
    onSuccess: (res) => {
      toast.success(`Revoked ${res.revokedCount} active session(s)`);
      void queryClient.invalidateQueries({ queryKey: ["admin-sessions", userUuid] });
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to revoke sessions"))
  });

  const hasActive = sessionsQuery.data?.some((s) => s.status === "ACTIVE");

  return (
    <div className="stack">
      <div className="notice warning">
        Session list tracks OAuth2 Bearer-token security sessions stored in <span className="mono">iam_security_session</span>.
        Browser <span className="mono">JSESSIONID</span> servlet sessions are not independently enumerated here. Raw tokens and cookies are never exposed.
      </div>
      <div className="row">
        <select className="input" style={{ width: "auto" }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value as typeof statusFilter)}>
          <option value="ALL">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="REVOKED">Revoked</option>
          <option value="EXPIRED">Expired</option>
        </select>
        <button
          className="button danger sm"
          type="button"
          disabled={!hasActive || revokeAll.isPending}
          onClick={() => {
            if (window.confirm("Revoke ALL active sessions for this user? They will need to sign in again.")) {
              revokeAll.mutate();
            }
          }}
        >
          Revoke all active sessions
        </button>
      </div>

      {sessionsQuery.isLoading && <p className="muted">Loading sessions…</p>}
      {sessionsQuery.isError && <div className="notice error">{extractApiError(sessionsQuery.error, "Unable to load sessions")}</div>}
      {!sessionsQuery.isLoading && sessionsQuery.data?.length === 0 && <p className="muted">No sessions found.</p>}

      {sessionsQuery.data && sessionsQuery.data.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Status</th><th>IP Address</th><th>User Agent</th><th>Last Activity</th><th>Expires</th><th>Action</th></tr></thead>
            <tbody>
              {sessionsQuery.data.map((s: AdminSecuritySession) => (
                <tr key={s.sessionId}>
                  <td>
                    <span className={`badge ${s.status === "ACTIVE" ? "success" : s.status === "REVOKED" ? "danger" : "warning"}`}>
                      {s.status}
                    </span>
                  </td>
                  <td className="mono">{s.ipAddress ?? "—"}</td>
                  <td className="wrap-cell">{s.userAgent ?? "Unknown"}</td>
                  <td>{new Date(s.lastActivityAt).toLocaleString()}</td>
                  <td>{new Date(s.expiresAt).toLocaleString()}</td>
                  <td>
                    {s.status === "ACTIVE" ? (
                      <button
                        className="button danger sm"
                        type="button"
                        onClick={() => {
                          if (window.confirm("Revoke this session?")) revokeOne.mutate(s.sessionId);
                        }}
                      >
                        Revoke
                      </button>
                    ) : <span className="muted">—</span>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function UserLoginHistoryTab({ userUuid }: { userUuid: string }) {
  const [page, setPage] = useState(0);
  const [resultFilter, setResultFilter] = useState<"all" | "success" | "failure">("all");
  const [search, setSearch] = useState("");

  const historyQuery = useQuery({
    queryKey: ["admin-login-history", userUuid, page, resultFilter, search],
    queryFn: () =>
      iamApi.adminLoginHistory(userUuid, {
        page,
        size: 10,
        successful: resultFilter === "all" ? undefined : resultFilter === "success",
        search
      })
  });

  return (
    <div className="stack">
      <div className="filter-bar">
        <input
          className="input"
          placeholder="Filter IP, user agent, reason…"
          value={search}
          onChange={(e) => {
            setPage(0);
            setSearch(e.target.value);
          }}
        />
        <select
          className="input"
          value={resultFilter}
          onChange={(e) => {
            setPage(0);
            setResultFilter(e.target.value as typeof resultFilter);
          }}
        >
          <option value="all">All results</option>
          <option value="success">Successful</option>
          <option value="failure">Failed</option>
        </select>
      </div>

      {historyQuery.isLoading && <p className="muted">Loading login history…</p>}
      {historyQuery.isError && <div className="notice error">{extractApiError(historyQuery.error, "Unable to load login history")}</div>}
      {!historyQuery.isLoading && historyQuery.data?.content.length === 0 && <p className="muted">No login attempts recorded.</p>}

      {historyQuery.data && historyQuery.data.content.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Timestamp</th><th>Result</th><th>IP Address</th><th>User Agent</th><th>Failure Reason</th></tr></thead>
            <tbody>
              {historyQuery.data.content.map((a: LoginAttempt, idx: number) => (
                <tr key={`${a.occurredAt}-${idx}`}>
                  <td>{new Date(a.occurredAt).toLocaleString()}</td>
                  <td><span className={`badge ${a.successful ? "success" : "danger"}`}>{a.successful ? "SUCCESS" : "FAILURE"}</span></td>
                  <td className="mono">{a.ipAddress ?? "—"}</td>
                  <td className="wrap-cell">{a.userAgent ?? "Unknown"}</td>
                  <td className="wrap-cell">{a.failureReason ?? "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="row">
        <button className="button secondary sm" type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
        <span className="muted">Page {page + 1} of {Math.max(historyQuery.data?.page.totalPages ?? 1, 1)}</span>
        <button
          className="button secondary sm"
          type="button"
          disabled={!historyQuery.data || historyQuery.data.page.totalPages <= page + 1}
          onClick={() => setPage(page + 1)}
        >
          Next
        </button>
      </div>
    </div>
  );
}

function UserSecurityTab({ userUuid, onChanged }: { userUuid: string; onChanged: () => void }) {
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [pwError, setPwError] = useState("");

  const securityQuery = useQuery({
    queryKey: ["admin-user-security", userUuid],
    queryFn: () => iamApi.adminUserSecurity(userUuid)
  });

  const toggle = useMutation({
    mutationFn: (op: "enable" | "disable" | "lock" | "unlock") => {
      if (op === "enable") return iamApi.activateUser(userUuid);
      if (op === "disable") return iamApi.deactivateUser(userUuid);
      if (op === "lock") return iamApi.lockUser(userUuid);
      return iamApi.unlockUser(userUuid);
    },
    onSuccess: (_d, op) => {
      toast.success(`Account ${op}d`);
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Action failed"))
  });

  const resetPw = useMutation({
    mutationFn: () => iamApi.resetUserPassword(userUuid, newPassword),
    onSuccess: () => {
      toast.success("Password reset and active sessions revoked");
      setNewPassword("");
      setConfirmPassword("");
      setPwError("");
      onChanged();
    },
    onError: (err) => setPwError(extractApiError(err, "Unable to reset password"))
  });

  if (securityQuery.isLoading) return <p className="muted">Loading security details…</p>;
  if (securityQuery.isError) return <div className="notice error">{extractApiError(securityQuery.error)}</div>;
  const s = securityQuery.data!;

  return (
    <div className="stack">
      <div className="field-grid">
        <div className="subcard"><span className="muted">Account enabled</span><div><span className={`badge ${s.enabled ? "success" : "danger"}`}>{s.enabled ? "Enabled" : "Disabled"}</span></div></div>
        <div className="subcard"><span className="muted">Lock status</span><div><span className={`badge ${s.locked ? "danger" : "success"}`}>{s.locked ? "Locked" : "Unlocked"}</span></div></div>
        <div className="subcard"><span className="muted">Failed login attempts</span><div><strong>{s.failedLoginAttempts}</strong></div></div>
        <div className="subcard"><span className="muted">Active OAuth2 sessions</span><div><strong>{s.activeSessionCount}</strong></div></div>
        <div className="subcard"><span className="muted">Last login</span><div><strong>{s.lastLoginAt ? new Date(s.lastLoginAt).toLocaleString() : "Never"}</strong></div></div>
        <div className="subcard"><span className="muted">Password changed</span><div><strong>{s.passwordChangedAt ? new Date(s.passwordChangedAt).toLocaleString() : "—"}</strong></div></div>
        <div className="subcard"><span className="muted">Linked identities</span><div><strong>{s.linkedIdentityCount} {s.linkedProviders.length > 0 ? `(${s.linkedProviders.join(", ")})` : ""}</strong></div></div>
        <div className="subcard"><span className="muted">Email verified</span><div><strong>{s.emailVerified ? "Verified" : "Unverified"}</strong></div></div>
      </div>

      {s.deactivationRequest && (
        <div className="notice warning">
          <strong>Deactivation request: {s.deactivationRequest.status}</strong> — requested{" "}
          {new Date(s.deactivationRequest.requestedAt).toLocaleString()}
          {s.deactivationRequest.reason ? ` · Reason: ${s.deactivationRequest.reason}` : ""}
        </div>
      )}

      <div className="actions">
        <button
          className="button secondary sm"
          type="button"
          onClick={() => {
            if (window.confirm(`${s.enabled ? "Disable" : "Enable"} account ${s.username}?`)) {
              toggle.mutate(s.enabled ? "disable" : "enable");
            }
          }}
        >
          {s.enabled ? "Disable account" : "Enable account"}
        </button>
        <button
          className="button secondary sm"
          type="button"
          onClick={() => {
            if (window.confirm(`${s.locked ? "Unlock" : "Lock"} account ${s.username}?`)) {
              toggle.mutate(s.locked ? "unlock" : "lock");
            }
          }}
        >
          {s.locked ? "Unlock account" : "Lock account"}
        </button>
      </div>

      <form
        className="subcard stack"
        onSubmit={(e) => {
          e.preventDefault();
          setPwError("");
          if (!PASSWORD_POLICY.test(newPassword)) {
            return setPwError("Password must be 12-128 chars with upper, lower, digit, and symbol.");
          }
          if (newPassword !== confirmPassword) {
            return setPwError("Passwords do not match.");
          }
          if (window.confirm(`Reset password for ${s.username}? All active OAuth2 sessions will be revoked.`)) {
            resetPw.mutate();
          }
        }}
      >
        <h3>Administrative password reset</h3>
        <p className="muted">Uses BCrypt hashing via the server password reset use case and revokes all active OAuth2 sessions.</p>
        {pwError && <div className="notice error">{pwError}</div>}
        <div className="field-grid">
          <label className="field-label">New password<input className="input" type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required /></label>
          <label className="field-label">Confirm password<input className="input" type="password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} required /></label>
        </div>
        <div className="actions">
          <button className="button danger sm" type="submit" disabled={resetPw.isPending}>Reset password</button>
        </div>
      </form>
    </div>
  );
}
