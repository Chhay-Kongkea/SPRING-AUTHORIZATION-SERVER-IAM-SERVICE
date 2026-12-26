import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { iamApi } from "../../api";
import type { Permission } from "../../types";
import { extractApiError } from "./errorUtils";

export function PermissionsAdminPage() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<"all" | "active" | "inactive">("all");
  const [selected, setSelected] = useState<Permission>();
  const [showCreate, setShowCreate] = useState(false);

  const [resource, setResource] = useState("");
  const [action, setAction] = useState("");
  const [description, setDescription] = useState("");
  const [formError, setFormError] = useState("");

  const [editResource, setEditResource] = useState("");
  const [editAction, setEditAction] = useState("");
  const [editDescription, setEditDescription] = useState("");
  const [editing, setEditing] = useState(false);

  const permsQuery = useQuery({
    queryKey: ["permissions", page, search, status],
    queryFn: () => iamApi.permissions(page, 10, search, status === "all" ? undefined : status === "active")
  });

  const assignmentCountQuery = useQuery({
    queryKey: ["permission-assignment-count", selected?.uuid],
    queryFn: () => iamApi.permissionAssignmentCount(selected!.uuid),
    enabled: Boolean(selected)
  });

  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ["permissions"] });
    void queryClient.invalidateQueries({ queryKey: ["permissions-all"] });
  };

  const createMutation = useMutation({
    mutationFn: () =>
      iamApi.createPermission({
        resource: resource.trim().toLowerCase(),
        action: action.trim().toLowerCase(),
        description: description.trim() || undefined
      }),
    onSuccess: (created) => {
      toast.success(`Permission ${created.name} created`);
      setResource("");
      setAction("");
      setDescription("");
      setFormError("");
      setShowCreate(false);
      refresh();
    },
    onError: (err) => setFormError(extractApiError(err, "Unable to create permission"))
  });

  const updateMutation = useMutation({
    mutationFn: () =>
      iamApi.updatePermission(selected!.uuid, {
        resource: editResource.trim().toLowerCase(),
        action: editAction.trim().toLowerCase(),
        description: editDescription.trim() || undefined
      }),
    onSuccess: (updated) => {
      toast.success(`Permission ${updated.name} updated`);
      setSelected(updated);
      setEditing(false);
      refresh();
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to update permission"))
  });

  const permAction = useMutation({
    mutationFn: ({ uuid, op }: { uuid: string; op: "activate" | "deactivate" | "delete" }) => {
      if (op === "activate") return iamApi.activatePermission(uuid);
      if (op === "deactivate") return iamApi.deactivatePermission(uuid);
      return iamApi.deletePermission(uuid);
    },
    onSuccess: (_d, vars) => {
      toast.success(`Permission ${vars.op}d`);
      if (vars.op === "delete" && selected?.uuid === vars.uuid) setSelected(undefined);
      refresh();
    },
    onError: (err) => toast.error(extractApiError(err, "Operation failed"))
  });

  return (
    <div className="stack">
      <div className="card stack">
        <div className="row">
          <div>
            <h1>Permissions</h1>
            <p className="muted">Define resource:action permission codes. Duplicate permission codes and unsafe deletions are blocked.</p>
          </div>
          <div className="actions">
            <span className="badge info">{permsQuery.data?.page.totalElements ?? 0} total</span>
            <button className="button" type="button" onClick={() => setShowCreate((v) => !v)}>
              {showCreate ? "Close form" : "Create permission"}
            </button>
          </div>
        </div>

        {showCreate && (
          <form
            className="subcard stack"
            onSubmit={(e) => {
              e.preventDefault();
              setFormError("");
              if (!/^[a-z0-9_-]+$/i.test(resource.trim()) || !/^[a-z0-9_-]+$/i.test(action.trim())) {
                return setFormError("Resource and action must use letters, digits, '-' or '_'.");
              }
              createMutation.mutate();
            }}
          >
            <h3>Create new permission</h3>
            {formError && <div className="notice error">{formError}</div>}
            <div className="field-grid">
              <label className="field-label">Resource<input className="input" placeholder="e.g. report" value={resource} onChange={(e) => setResource(e.target.value)} required /></label>
              <label className="field-label">Action<input className="input" placeholder="e.g. export" value={action} onChange={(e) => setAction(e.target.value)} required /></label>
              <label className="field-label">Description<input className="input" value={description} onChange={(e) => setDescription(e.target.value)} /></label>
            </div>
            <div className="muted">Permission code preview: <span className="mono">{resource.trim().toLowerCase() || "resource"}:{action.trim().toLowerCase() || "action"}</span></div>
            <div className="actions">
              <button className="button" type="submit" disabled={createMutation.isPending}>Create permission</button>
            </div>
          </form>
        )}

        <div className="filter-bar">
          <input
            className="input"
            placeholder="Search name, resource, action…"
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

        {permsQuery.isLoading && <p className="muted">Loading permissions…</p>}
        {permsQuery.isError && <div className="notice error">{extractApiError(permsQuery.error, "Unable to load permissions")}</div>}
        {!permsQuery.isLoading && permsQuery.data?.content.length === 0 && <p className="muted">No permissions found.</p>}

        {permsQuery.data && permsQuery.data.content.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead><tr><th>Code</th><th>Resource</th><th>Action</th><th>Type</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {permsQuery.data.content.map((row: Permission) => (
                  <tr key={row.uuid}>
                    <td>
                      <button
                        className="button secondary sm mono"
                        type="button"
                        onClick={() => {
                          setSelected(row);
                          setEditing(false);
                        }}
                      >
                        {row.name}
                      </button>
                    </td>
                    <td>{row.resource}</td>
                    <td>{row.action}</td>
                    <td><span className={`badge ${row.system ? "warning" : "info"}`}>{row.system ? "System" : "Custom"}</span></td>
                    <td><span className={`badge ${row.active ? "success" : "danger"}`}>{row.active ? "Active" : "Inactive"}</span></td>
                    <td>
                      <div className="actions">
                        <button
                          className="button secondary sm"
                          type="button"
                          onClick={() => {
                            if (window.confirm(`${row.active ? "Deactivate" : "Activate"} ${row.name}?`)) {
                              permAction.mutate({ uuid: row.uuid, op: row.active ? "deactivate" : "activate" });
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
                            if (window.confirm(`Delete permission ${row.name}? Permissions still assigned to roles or users cannot be deleted.`)) {
                              permAction.mutate({ uuid: row.uuid, op: "delete" });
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
          <span className="muted">Page {page + 1} of {Math.max(permsQuery.data?.page.totalPages ?? 1, 1)}</span>
          <button
            className="button secondary sm"
            type="button"
            disabled={!permsQuery.data || permsQuery.data.page.totalPages <= page + 1}
            onClick={() => setPage(page + 1)}
          >
            Next
          </button>
        </div>
      </div>

      {selected && (
        <div className="card stack">
          <div className="row">
            <div>
              <h2 className="mono">{selected.name}</h2>
              <p className="muted">
                {selected.description ?? "No description"} · Active assignments:{" "}
                <strong>{assignmentCountQuery.data?.activeAssignments ?? 0}</strong>
              </p>
            </div>
            <div className="actions">
              {!selected.system && (
                <button
                  className="button secondary sm"
                  type="button"
                  onClick={() => {
                    setEditResource(selected.resource);
                    setEditAction(selected.action);
                    setEditDescription(selected.description ?? "");
                    setEditing((v) => !v);
                  }}
                >
                  {editing ? "Cancel edit" : "Edit permission"}
                </button>
              )}
              <button className="button secondary sm" type="button" onClick={() => setSelected(undefined)}>Close</button>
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
                <label className="field-label">Resource<input className="input" value={editResource} onChange={(e) => setEditResource(e.target.value)} required /></label>
                <label className="field-label">Action<input className="input" value={editAction} onChange={(e) => setEditAction(e.target.value)} required /></label>
                <label className="field-label">Description<input className="input" value={editDescription} onChange={(e) => setEditDescription(e.target.value)} /></label>
              </div>
              <div className="actions">
                <button className="button sm" type="submit" disabled={updateMutation.isPending}>Save changes</button>
              </div>
            </form>
          )}
        </div>
      )}
    </div>
  );
}
