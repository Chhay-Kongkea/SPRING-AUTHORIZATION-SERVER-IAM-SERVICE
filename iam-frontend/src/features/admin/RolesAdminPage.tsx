import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { iamApi } from "../../api";
import type { Role } from "../../types";
import { extractApiError } from "./errorUtils";

export function RolesAdminPage() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<"all" | "active" | "inactive">("all");
  const [selectedUuid, setSelectedUuid] = useState<string>();
  const [showCreate, setShowCreate] = useState(false);

  const [newName, setNewName] = useState("");
  const [newDesc, setNewDesc] = useState("");
  const [newPermIds, setNewPermIds] = useState<string[]>([]);
  const [formError, setFormError] = useState("");

  const rolesQuery = useQuery({
    queryKey: ["roles", page, search, status],
    queryFn: () => iamApi.roles(page, 10, search, status === "all" ? undefined : status === "active")
  });

  const permissionsQuery = useQuery({
    queryKey: ["permissions-all"],
    queryFn: () => iamApi.permissions(0, 100)
  });

  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ["roles"] });
    void queryClient.invalidateQueries({ queryKey: ["roles-all"] });
    if (selectedUuid) {
      void queryClient.invalidateQueries({ queryKey: ["role", selectedUuid] });
      void queryClient.invalidateQueries({ queryKey: ["role-permissions", selectedUuid] });
      void queryClient.invalidateQueries({ queryKey: ["role-user-count", selectedUuid] });
    }
  };

  const createMutation = useMutation({
    mutationFn: () =>
      iamApi.createRole({
        name: newName.trim().toUpperCase(),
        description: newDesc.trim() || undefined,
        permissionUuids: newPermIds.length > 0 ? newPermIds : undefined
      }),
    onSuccess: (created) => {
      toast.success(`Role ${created.name} created`);
      setNewName("");
      setNewDesc("");
      setNewPermIds([]);
      setFormError("");
      setShowCreate(false);
      refresh();
    },
    onError: (err) => setFormError(extractApiError(err, "Unable to create role"))
  });

  const roleAction = useMutation({
    mutationFn: ({ uuid, op }: { uuid: string; op: "activate" | "deactivate" | "delete" }) => {
      if (op === "activate") return iamApi.activateRole(uuid);
      if (op === "deactivate") return iamApi.deactivateRole(uuid);
      return iamApi.deleteRole(uuid);
    },
    onSuccess: (_d, vars) => {
      toast.success(`Role ${vars.op}d`);
      if (vars.op === "delete" && vars.uuid === selectedUuid) setSelectedUuid(undefined);
      refresh();
    },
    onError: (err) => toast.error(extractApiError(err, "Operation failed"))
  });

  return (
    <div className="stack">
      <div className="card stack">
        <div className="row">
          <div>
            <h1>Roles</h1>
            <p className="muted">Create, update, inspect, and manage permission sets for IAM roles.</p>
          </div>
          <div className="actions">
            <span className="badge info">{rolesQuery.data?.page.totalElements ?? 0} total</span>
            <button className="button" type="button" onClick={() => setShowCreate((v) => !v)}>
              {showCreate ? "Close form" : "Create role"}
            </button>
          </div>
        </div>

        {showCreate && (
          <form
            className="subcard stack"
            onSubmit={(e) => {
              e.preventDefault();
              setFormError("");
              if (newName.trim().length < 2) return setFormError("Role name must be at least 2 characters.");
              createMutation.mutate();
            }}
          >
            <h3>Create new role</h3>
            {formError && <div className="notice error">{formError}</div>}
            <div className="field-grid">
              <label className="field-label">Role name<input className="input" placeholder="e.g. AUDITOR" value={newName} onChange={(e) => setNewName(e.target.value)} required /></label>
              <label className="field-label">Description<input className="input" value={newDesc} onChange={(e) => setNewDesc(e.target.value)} /></label>
            </div>
            <div>
              <span className="field-label">Initial permissions</span>
              <div className="pill-list" style={{ marginTop: 6 }}>
                {(permissionsQuery.data?.content ?? []).filter((p) => p.active).map((perm) => (
                  <label className="checkbox-row" key={perm.uuid}>
                    <input
                      type="checkbox"
                      checked={newPermIds.includes(perm.uuid)}
                      onChange={(e) =>
                        setNewPermIds((prev) =>
                          e.target.checked ? [...prev, perm.uuid] : prev.filter((id) => id !== perm.uuid)
                        )
                      }
                    />
                    <span className="mono">{perm.name}</span>
                  </label>
                ))}
              </div>
            </div>
            <div className="actions">
              <button className="button" type="submit" disabled={createMutation.isPending}>Create role</button>
            </div>
          </form>
        )}

        <div className="filter-bar">
          <input
            className="input"
            placeholder="Search role name or description…"
            value={search}
            onChange={(e) => {
              setPage(0);
              setSearch(e.target.value);
            }}
          />
          <select
            className="input"
            value={status}
            onChange={(e) => {
              setPage(0);
              setStatus(e.target.value as typeof status);
            }}
          >
            <option value="all">All statuses</option>
            <option value="active">Active</option>
            <option value="inactive">Inactive</option>
          </select>
        </div>

        {rolesQuery.isLoading && <p className="muted">Loading roles…</p>}
        {rolesQuery.isError && <div className="notice error">{extractApiError(rolesQuery.error, "Unable to load roles")}</div>}
        {!rolesQuery.isLoading && rolesQuery.data?.content.length === 0 && <p className="muted">No roles found.</p>}

        {rolesQuery.data && rolesQuery.data.content.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead><tr><th>Name</th><th>Description</th><th>Type</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {rolesQuery.data.content.map((row: Role) => (
                  <tr key={row.uuid}>
                    <td>
                      <button className="button secondary sm" type="button" onClick={() => setSelectedUuid(row.uuid)}>
                        {row.name}
                      </button>
                    </td>
                    <td className="wrap-cell">{row.description ?? "—"}</td>
                    <td><span className={`badge ${row.system ? "warning" : "info"}`}>{row.system ? "System" : "Custom"}</span></td>
                    <td><span className={`badge ${row.active ? "success" : "danger"}`}>{row.active ? "Active" : "Inactive"}</span></td>
                    <td>
                      <div className="actions">
                        <button
                          className="button secondary sm"
                          type="button"
                          onClick={() => {
                            if (window.confirm(`${row.active ? "Deactivate" : "Activate"} role ${row.name}?`)) {
                              roleAction.mutate({ uuid: row.uuid, op: row.active ? "deactivate" : "activate" });
                            }
                          }}
                        >
                          {row.active ? "Deactivate" : "Activate"}
                        </button>
                        <button
                          className="button danger sm"
                          type="button"
                          disabled={Boolean(row.system)}
                          onClick={() => {
                            if (window.confirm(`Delete role ${row.name}? Roles assigned to active users cannot be deleted.`)) {
                              roleAction.mutate({ uuid: row.uuid, op: "delete" });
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
          <button className="button secondary sm" type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <span className="muted">Page {page + 1} of {Math.max(rolesQuery.data?.page.totalPages ?? 1, 1)}</span>
          <button
            className="button secondary sm"
            type="button"
            disabled={!rolesQuery.data || rolesQuery.data.page.totalPages <= page + 1}
            onClick={() => setPage(page + 1)}
          >
            Next
          </button>
        </div>
      </div>

      {selectedUuid && (
        <RoleDetailPanel
          roleUuid={selectedUuid}
          allPermissions={permissionsQuery.data?.content ?? []}
          onClose={() => setSelectedUuid(undefined)}
          onChanged={refresh}
        />
      )}
    </div>
  );
}

function RoleDetailPanel({
  roleUuid,
  allPermissions,
  onClose,
  onChanged
}: {
  roleUuid: string;
  allPermissions: Array<{ uuid: string; name: string; active: boolean }>;
  onClose: () => void;
  onChanged: () => void;
}) {
  const roleQuery = useQuery({ queryKey: ["role", roleUuid], queryFn: () => iamApi.role(roleUuid) });
  const permsQuery = useQuery({ queryKey: ["role-permissions", roleUuid], queryFn: () => iamApi.rolePermissions(roleUuid) });
  const countQuery = useQuery({ queryKey: ["role-user-count", roleUuid], queryFn: () => iamApi.roleUserCount(roleUuid) });

  const [editName, setEditName] = useState("");
  const [editDesc, setEditDesc] = useState("");
  const [editing, setEditing] = useState(false);
  const [permToAdd, setPermToAdd] = useState("");

  const updateMutation = useMutation({
    mutationFn: () => iamApi.updateRole(roleUuid, { name: editName.trim().toUpperCase(), description: editDesc.trim() || undefined }),
    onSuccess: () => {
      toast.success("Role updated");
      setEditing(false);
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to update role"))
  });

  const assignPerm = useMutation({
    mutationFn: () => iamApi.assignRolePermissions(roleUuid, [permToAdd]),
    onSuccess: () => {
      toast.success("Permission assigned to role");
      setPermToAdd("");
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to assign permission"))
  });

  const revokePerm = useMutation({
    mutationFn: (permUuid: string) => iamApi.revokeRolePermission(roleUuid, permUuid),
    onSuccess: () => {
      toast.success("Permission removed from role");
      onChanged();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to remove permission"))
  });

  const assigned = permsQuery.data ?? [];
  const available = allPermissions.filter((p) => p.active && !assigned.some((a) => a.uuid === p.uuid));

  return (
    <div className="card stack">
      <div className="row">
        <div>
          <h2>Role: {roleQuery.data?.name ?? "…"}</h2>
          <p className="muted">
            {roleQuery.data?.description ?? "No description"} · Active users: <strong>{countQuery.data?.activeUsers ?? 0}</strong>
          </p>
        </div>
        <div className="actions">
          {roleQuery.data && !roleQuery.data.system && (
            <button
              className="button secondary sm"
              type="button"
              onClick={() => {
                setEditName(roleQuery.data.name);
                setEditDesc(roleQuery.data.description ?? "");
                setEditing((v) => !v);
              }}
            >
              {editing ? "Cancel edit" : "Edit role"}
            </button>
          )}
          <button className="button secondary sm" type="button" onClick={onClose}>Close</button>
        </div>
      </div>

      {editing && (
        <form
          className="subcard stack"
          onSubmit={(e) => {
            e.preventDefault();
            updateMutation.mutate();
          }}
        >
          <div className="field-grid">
            <label className="field-label">Role name<input className="input" value={editName} onChange={(e) => setEditName(e.target.value)} required /></label>
            <label className="field-label">Description<input className="input" value={editDesc} onChange={(e) => setEditDesc(e.target.value)} /></label>
          </div>
          <div className="actions">
            <button className="button sm" type="submit" disabled={updateMutation.isPending}>Save changes</button>
          </div>
        </form>
      )}

      <div className="subcard stack">
        <h3>Assign permission to role</h3>
        <div className="filter-bar">
          <select className="input" value={permToAdd} onChange={(e) => setPermToAdd(e.target.value)}>
            <option value="">Select active permission…</option>
            {available.map((p) => (
              <option key={p.uuid} value={p.uuid}>{p.name}</option>
            ))}
          </select>
          <button className="button sm" type="button" disabled={!permToAdd || assignPerm.isPending} onClick={() => assignPerm.mutate()}>
            Add permission
          </button>
        </div>
      </div>

      {permsQuery.isLoading ? <p className="muted">Loading role permissions…</p> : assigned.length === 0 ? (
        <p className="muted">No permissions assigned to this role.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Permission</th><th>Description</th><th>Assigned</th><th>Action</th></tr></thead>
            <tbody>
              {assigned.map((p) => (
                <tr key={p.uuid}>
                  <td className="mono">{p.name}</td>
                  <td className="wrap-cell">{p.description ?? "—"}</td>
                  <td>{new Date(p.assignedAt).toLocaleString()}</td>
                  <td>
                    <button
                      className="button danger sm"
                      type="button"
                      onClick={() => {
                        if (window.confirm(`Remove permission ${p.name} from role ${roleQuery.data?.name}?`)) {
                          revokePerm.mutate(p.uuid);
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
