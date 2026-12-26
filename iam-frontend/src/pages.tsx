import { useState } from "react";
import { useLocation } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { useTranslation } from "react-i18next";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { toast } from "sonner";
import { BarChart, Bar, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { iamApi } from "./api";
import type { ConnectedApplication, Identity, OAuthClient, Permission, Role, User } from "./types";

export function LoginPage({ error }: { error?: string }) { const auth = useAuth(); const location = useLocation(); const { t } = useTranslation(); const reason = new URLSearchParams(window.location.search).get("reason"); const message = error ?? (reason === "session-expired" ? "Your session expired. Please sign in again." : t("signIn")); return <div className="login"><div className="card login-card"><h1>{t("brand")}</h1><p className="muted">{message}</p><button className="button" disabled={auth.isLoading || Boolean(auth.activeNavigator)} onClick={() => void auth.signinRedirect({ state: { returnTo: location.state?.from ?? "/" } })}>{auth.activeNavigator === "signinRedirect" ? "Redirecting…" : t("signIn")}</button></div></div>; }

const registrationSchema = z.object({ username: z.string().min(3), email: z.string().email(), givenName: z.string().min(1), familyName: z.string().min(1), password: z.string().min(12), confirmPassword: z.string() }).refine((value) => value.password === value.confirmPassword, { path: ["confirmPassword"], message: "Passwords do not match" });
type Registration = z.infer<typeof registrationSchema>;
export function RegisterPage() { const { t } = useTranslation(); const [error, setError] = useState(""); const form = useForm<Registration>({ resolver: zodResolver(registrationSchema) }); const submit = async (values: Registration) => { try { await fetch("/api/auth/register", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(values) }); window.location.assign("/login"); } catch { setError("Registration failed"); } }; return <div className="login"><form className="card login-card" onSubmit={form.handleSubmit(submit)}><h1>{t("brand")}</h1>{error && <p>{error}</p>}{(["username", "email", "givenName", "familyName", "password", "confirmPassword"] as const).map((field) => <label key={field}>{field}<input className="input" type={field.toLowerCase().includes("password") ? "password" : field === "email" ? "email" : "text"} {...form.register(field)} /></label>)}<button className="button" type="submit">{t("save")}</button></form></div>; }

export function DashboardPage() { const { t } = useTranslation(); const me = useQuery({ queryKey: ["me"], queryFn: iamApi.me }); const admin = useQuery({ queryKey: ["admin-overview"], queryFn: iamApi.adminOverview, enabled: Boolean(me.data?.roles.some((role) => role.name === "ADMIN")) }); const chart = admin.data ? [{ name: "Users", value: admin.data.totalUsers }, { name: "Active", value: admin.data.activeUsers }, { name: "Roles", value: admin.data.totalRoles }, { name: "Permissions", value: admin.data.totalPermissions }, { name: "Clients", value: admin.data.totalClients }] : []; return <><div className="row"><div><h1>{t("dashboard")}</h1><p className="muted">{me.data?.name ?? t("loading")}</p></div></div><div className="grid"><div className="card"><h3>{t("profile")}</h3><p>{me.data?.email}</p></div><div className="card"><h3>{t("users")}</h3><p>{me.data?.roles?.map((role) => role.name).join(", ") || "USER"}</p></div><div className="card"><h3>{t("security")}</h3><p>{me.data?.emailVerified ? "Email verified" : "Email not verified"}</p></div></div>{admin.data && <div className="card"><h2>Administration overview</h2><div className="h-72"><ResponsiveContainer width="100%" height="100%"><BarChart data={chart}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="name" /><YAxis allowDecimals={false} /><Tooltip /><Bar dataKey="value" fill="#7c3aed" radius={[6, 6, 0, 0]} /></BarChart></ResponsiveContainer></div><div className="table-wrap"><table><thead><tr><th>Event</th><th>Description</th><th>Time</th></tr></thead><tbody>{admin.data.recentActivity.map((item, index) => <tr key={`${item.occurredAt}-${index}`}><td>{item.eventType}</td><td>{item.description}</td><td>{new Date(item.occurredAt).toLocaleString()}</td></tr>)}</tbody></table></div></div>}</>; }

export function ProfilePage() { const query = useQuery({ queryKey: ["me"], queryFn: iamApi.me }); const client = useQueryClient(); const form = useForm({ values: query.data ? { givenName: query.data.name.split(" ")[0], familyName: query.data.name.split(" ").slice(1).join(" "), locale: query.data.locale } : undefined }); const update = useMutation({ mutationFn: iamApi.updateMe, onSuccess: () => { toast.success("Profile updated"); void client.invalidateQueries({ queryKey: ["me"] }); } }); return <div className="card"><h1>Profile</h1><p className="muted">{query.data?.email}</p><form onSubmit={form.handleSubmit((value) => update.mutate(value))}><label>Given name<input className="input" {...form.register("givenName")} /></label><label>Family name<input className="input" {...form.register("familyName")} /></label><label>Language<select className="input" {...form.register("locale")}><option value="en">English</option><option value="km">Khmer</option></select></label><br /><button className="button" type="submit">Save</button></form></div>; }

export function SecurityPage() {
  const auth = useAuth();
  const form = useForm({
    defaultValues: {
      currentPassword: "",
      newPassword: "",
      confirmPassword: ""
    }
  });
  const sessions = useQuery({
    queryKey: ["security-sessions"],
    queryFn: iamApi.sessions
  });
  const loginHistory = useQuery({
    queryKey: ["login-history"],
    queryFn: () => iamApi.loginHistory()
  });
  const queryClient = useQueryClient();
  const passwordMutation = useMutation({
    mutationFn: iamApi.changePassword,
    onSuccess: () => {
      toast.success("Password changed");
      form.reset();
    }
  });
  const revokeMutation = useMutation({
    mutationFn: iamApi.revokeSession,
    onSuccess: () => {
      toast.success("Session terminated");
      void queryClient.invalidateQueries({ queryKey: ["security-sessions"] });
    }
  });
  const revokeOthersMutation = useMutation({
    mutationFn: iamApi.revokeOtherSessions,
    onSuccess: () => {
      toast.success("Other sessions terminated");
      void queryClient.invalidateQueries({ queryKey: ["security-sessions"] });
    }
  });
  const revokeCurrentMutation = useMutation({
    mutationFn: iamApi.revokeCurrentSession,
    onSuccess: async () => {
      await auth.removeUser();
      window.location.assign("/login");
    }
  });

  return (
    <div className="grid">
      <div className="card">
        <h1>Security</h1>
        <form onSubmit={form.handleSubmit((values) => passwordMutation.mutate(values))}>
          <label>
            Current password
            <input
              className="input"
              type="password"
              {...form.register("currentPassword", { required: true })}
            />
          </label>
          <label>
            New password
            <input
              className="input"
              type="password"
              {...form.register("newPassword", { required: true })}
            />
          </label>
          <label>
            Confirm password
            <input
              className="input"
              type="password"
              {...form.register("confirmPassword", { required: true })}
            />
          </label>
          <br />
          <button className="button" type="submit">
            Change password
          </button>
        </form>
      </div>

      <div className="card">
        <div className="row">
          <div>
            <h2>Active sessions</h2>
            <p className="muted">Review and terminate signed-in devices.</p>
          </div>
          <button
            className="button secondary"
            type="button"
            onClick={() => revokeOthersMutation.mutate()}
          >
            Sign out other devices
          </button>
        </div>
        {sessions.data?.map((session) => (
          <div className="row" key={session.sessionId}>
            <div>
              <strong>{session.current ? "This device" : "Signed-in device"}</strong>
              <div className="muted">{session.userAgent ?? "Unknown browser"}</div>
              <div className="muted">
                {session.ipAddress} · Last active {new Date(session.lastActivityAt).toLocaleString()}
              </div>
            </div>
            {session.current ? (
              <button
                className="button danger"
                type="button"
                onClick={() => revokeCurrentMutation.mutate()}
              >
                Sign out
              </button>
            ) : (
              <button
                className="button danger"
                type="button"
                onClick={() => revokeMutation.mutate(session.sessionId)}
              >
                Terminate
              </button>
            )}
          </div>
        ))}
      </div>

      <div className="card">
        <h2>Login history</h2>
        {loginHistory.data?.map((attempt, index) => (
          <div className="row" key={`${attempt.occurredAt}-${index}`}>
            <div>
              <strong>{attempt.successful ? "Successful sign-in" : "Failed sign-in"}</strong>
              <div className="muted">{new Date(attempt.occurredAt).toLocaleString()}</div>
              <div className="muted">
                {attempt.ipAddress ?? "Unknown address"} · {attempt.userAgent ?? "Unknown browser"}
              </div>
            </div>
            {!attempt.successful && <span className="muted">{attempt.failureReason}</span>}
          </div>
        ))}
      </div>
    </div>
  );
}

export function LinkedAccountsPage() { const query = useQuery({ queryKey: ["identities"], queryFn: iamApi.identities }); const mutation = useMutation({ mutationFn: iamApi.unlinkIdentity, onSuccess: () => { toast.success("Account unlinked"); void query.refetch(); } }); return <div className="card"><h1>Linked accounts</h1>{query.data?.map((identity: Identity) => <div className="row" key={identity.uuid}><span><strong>{identity.provider}</strong><br /><span className="muted">{identity.email}</span></span><button className="button danger" onClick={() => mutation.mutate(identity.uuid)}>Unlink</button></div>)}</div>; }

export function ConnectedApplicationsPage() {
  const query = useQuery({ queryKey: ["connected-applications"], queryFn: iamApi.connectedApplications });
  const revoke = useMutation({ mutationFn: iamApi.revokeConnectedApplication, onSuccess: () => { toast.success("Application access revoked"); void query.refetch(); } });
  return <div className="card"><h1>Connected applications</h1><p className="muted">Review applications that can access your IAM account.</p>{query.data?.length === 0 && <p className="muted">No connected applications.</p>}{query.data?.map((app: ConnectedApplication) => <div className="row" key={app.id}><div><strong>{app.name}</strong><div className="muted">{app.scopes}</div></div><button className="button danger" onClick={() => revoke.mutate(app.id)}>Revoke</button></div>)}</div>;
}

function DataTable<T extends { uuid: string }>({ title, rows, columns }: { title: string; rows: T[]; columns: Array<[string, (row: T) => string]> }) { return <div className="card"><h1>{title}</h1><div className="table-wrap"><table><thead><tr>{columns.map(([label]) => <th key={label}>{label}</th>)}</tr></thead><tbody>{rows.map((row) => <tr key={row.uuid}>{columns.map(([label, value]) => <td key={label}>{value(row)}</td>)}</tr>)}</tbody></table></div></div>; }
export function UsersPage() {
  const query = useQuery({ queryKey: ["users"], queryFn: () => iamApi.users() });
  const client = useQueryClient();
  const action = useMutation({ mutationFn: ({ uuid, operation }: { uuid: string; operation: "enable" | "disable" | "lock" | "unlock" | "delete" }) => operation === "delete" ? iamApi.deleteUser(uuid) : operation === "enable" ? iamApi.activateUser(uuid) : operation === "disable" ? iamApi.deactivateUser(uuid) : operation === "lock" ? iamApi.lockUser(uuid) : iamApi.unlockUser(uuid), onSuccess: () => { toast.success("User updated"); void client.invalidateQueries({ queryKey: ["users"] }); } });
  return <div className="card"><h1>Users</h1><div className="table-wrap"><table><thead><tr><th>Username</th><th>Email</th><th>Status</th><th>Roles</th><th>Actions</th></tr></thead><tbody>{query.data?.content.map((row: User) => <tr key={row.uuid}><td>{row.username}</td><td>{row.email}</td><td>{row.enabled ? "Active" : "Disabled"}</td><td>{row.roles.map((role) => role.name).join(", ")}</td><td className="actions"><button className="button secondary" onClick={() => action.mutate({ uuid: row.uuid, operation: row.enabled ? "disable" : "enable" })}>{row.enabled ? "Disable" : "Enable"}</button><button className="button danger" onClick={() => action.mutate({ uuid: row.uuid, operation: "delete" })}>Delete</button></td></tr>)}</tbody></table></div></div>;
}
export function RolesPage() { const query = useQuery({ queryKey: ["roles"], queryFn: () => iamApi.roles() }); const client = useQueryClient(); const action = useMutation({ mutationFn: ({ uuid, operation }: { uuid: string; operation: "activate" | "deactivate" | "delete" }) => operation === "activate" ? iamApi.activateRole(uuid) : operation === "deactivate" ? iamApi.deactivateRole(uuid) : iamApi.deleteRole(uuid), onSuccess: () => { toast.success("Role updated"); void client.invalidateQueries({ queryKey: ["roles"] }); } }); return <div className="card"><h1>Roles</h1><div className="table-wrap"><table><thead><tr><th>Name</th><th>Status</th><th>Actions</th></tr></thead><tbody>{query.data?.content.map((row: Role) => <tr key={row.uuid}><td>{row.name}</td><td>{row.active ? "Active" : "Inactive"}</td><td><button className="button secondary" onClick={() => action.mutate({ uuid: row.uuid, operation: row.active ? "deactivate" : "activate" })}>{row.active ? "Deactivate" : "Activate"}</button><button className="button danger" onClick={() => action.mutate({ uuid: row.uuid, operation: "delete" })}>Delete</button></td></tr>)}</tbody></table></div></div>; }
export function PermissionsPage() { const query = useQuery({ queryKey: ["permissions"], queryFn: () => iamApi.permissions() }); const client = useQueryClient(); const action = useMutation({ mutationFn: ({ uuid, operation }: { uuid: string; operation: "activate" | "deactivate" | "delete" }) => operation === "activate" ? iamApi.activatePermission(uuid) : operation === "deactivate" ? iamApi.deactivatePermission(uuid) : iamApi.deletePermission(uuid), onSuccess: () => { toast.success("Permission updated"); void client.invalidateQueries({ queryKey: ["permissions"] }); } }); return <div className="card"><h1>Permissions</h1><div className="table-wrap"><table><thead><tr><th>Name</th><th>Resource</th><th>Action</th><th>Status</th><th>Actions</th></tr></thead><tbody>{query.data?.content.map((row: Permission) => <tr key={row.uuid}><td>{row.name}</td><td>{row.resource}</td><td>{row.action}</td><td>{row.active ? "Active" : "Inactive"}</td><td><button className="button secondary" onClick={() => action.mutate({ uuid: row.uuid, operation: row.active ? "deactivate" : "activate" })}>{row.active ? "Deactivate" : "Activate"}</button><button className="button danger" onClick={() => action.mutate({ uuid: row.uuid, operation: "delete" })}>Delete</button></td></tr>)}</tbody></table></div></div>; }

export function ClientsPage() {
  const query = useQuery({ queryKey: ["clients"], queryFn: iamApi.clients });
  const client = useQueryClient();
  const remove = useMutation({ mutationFn: iamApi.deleteClient, onSuccess: () => { toast.success("Client deleted"); void client.invalidateQueries({ queryKey: ["clients"] }); } });
  return <div className="card"><h1>OAuth clients</h1><p className="muted">Manage registered OAuth2/OIDC applications and redirect URIs.</p><div className="table-wrap"><table><thead><tr><th>Name</th><th>Client ID</th><th>Grant types</th><th>Scopes</th><th>Actions</th></tr></thead><tbody>{query.data?.map((row: OAuthClient) => <tr key={row.id}><td>{row.clientName}</td><td>{row.clientId}</td><td>{row.grantTypes.join(", ")}</td><td>{row.scopes.join(", ")}</td><td><button className="button danger" onClick={() => remove.mutate(row.clientId)}>Delete</button></td></tr>)}</tbody></table></div></div>;
}
export function NotFoundPage() { return <div className="card"><h1>Not found</h1></div>; }
