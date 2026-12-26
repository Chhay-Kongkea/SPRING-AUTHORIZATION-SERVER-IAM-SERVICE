import type {
  AccountActivity,
  AccountDeactivation,
  AdminOverview,
  AdminSecuritySession,
  AdminUserSecurity,
  AuditLogEntry,
  ConnectedApplication,
  Identity,
  LoginAttempt,
  OAuthClient,
  OAuthClientPayload,
  Page,
  Permission,
  Role,
  RolePermissionDetail,
  RotatedClientSecret,
  SecuritySession,
  SystemSetting,
  User,
  UserAuthorities
} from "./types";
import { http } from "./lib/axios";

export const api = http;

export const iamApi = {
  register: (body: {
    username: string;
    email: string;
    givenName: string;
    familyName: string;
    password: string;
    confirmPassword: string;
    locale: "en" | "km";
  }) => api.post("/auth/register", body).then((response) => response.data),
  me: () => api.get<User>("/me").then((response) => response.data),
  updateMe: (body: Partial<User>) => api.patch<User>("/me", body).then((response) => response.data),
  changePassword: (body: { currentPassword: string; newPassword: string; confirmPassword: string }) =>
    api.put("/me/password", body),
  activity: (params?: { limit?: number; offset?: number; eventType?: string }) =>
    api.get<AccountActivity[]>("/me/activity", { params }).then((response) => response.data),
  deactivationStatus: () => api.get<AccountDeactivation>("/me/deactivation").then((response) => response.data),
  requestDeactivation: (reason?: string) =>
    api.post<AccountDeactivation>("/me/deactivation", { reason }).then((response) => response.data),
  identities: () => api.get<Identity[]>("/me/identities").then((response) => response.data),
  unlinkIdentity: (uuid: string) => api.delete(`/me/identities/${uuid}`),
  connectedApplications: () => api.get<ConnectedApplication[]>("/me/apps").then((response) => response.data),
  revokeConnectedApplication: (clientId: string) => api.delete(`/me/apps/${encodeURIComponent(clientId)}`),
  sessions: () => api.get<SecuritySession[]>("/me/sessions").then((response) => response.data),
  revokeSession: (sessionId: string) => api.delete(`/me/sessions/${sessionId}`),
  revokeOtherSessions: () => api.post("/me/sessions/revoke-others"),
  revokeCurrentSession: () => api.post("/me/sessions/current/revoke"),
  loginHistory: (limit = 50) =>
    api.get<LoginAttempt[]>("/me/login-history", { params: { limit } }).then((response) => response.data),

  // Users
  users: (page = 0, size = 20, search?: string, enabled?: boolean) =>
    api.get<Page<User>>("/users", {
      params: { page, size, sort: "createdAt", direction: "DESC", search: search || undefined, enabled }
    }).then((response) => response.data),
  user: (uuid: string) => api.get<User>(`/users/${uuid}`).then((response) => response.data),
  userAuthorities: (uuid: string) => api.get<UserAuthorities>(`/users/${uuid}/authorities`).then((response) => response.data),
  createUser: (body: Record<string, unknown>) => api.post<User>("/users", body).then((response) => response.data),
  updateUser: (uuid: string, body: Record<string, unknown>) =>
    api.patch<User>(`/users/${uuid}`, body).then((response) => response.data),
  deleteUser: (uuid: string) => api.delete(`/users/${uuid}`),
  activateUser: (uuid: string) => api.post(`/users/${uuid}/enable`),
  deactivateUser: (uuid: string) => api.post(`/users/${uuid}/disable`),
  lockUser: (uuid: string) => api.post(`/users/${uuid}/lock`),
  unlockUser: (uuid: string) => api.post(`/users/${uuid}/unlock`),
  resetUserPassword: (uuid: string, newPassword: string) => api.put(`/users/${uuid}/password`, { newPassword }),
  assignUserRoles: (uuid: string, roleUuids: string[], reason?: string, expiresAt?: string) =>
    api.post(`/users/${uuid}/roles`, { roleUuids, reason: reason || undefined, expiresAt: expiresAt || undefined }),
  revokeUserRole: (uuid: string, roleUuid: string, reason?: string) =>
    api.delete(`/users/${uuid}/roles/${roleUuid}`, { params: { reason: reason || "Revoked by administrator" } }),
  assignUserPermissions: (
    uuid: string,
    permissionUuids: string[],
    effect: "GRANT" | "DENY" = "GRANT",
    reason?: string,
    expiresAt?: string
  ) =>
    api.post(`/users/${uuid}/permissions`, {
      permissionUuids,
      effect,
      reason: reason || undefined,
      expiresAt: expiresAt || undefined
    }),
  revokeUserPermission: (uuid: string, permissionUuid: string, effect: "GRANT" | "DENY" = "GRANT", reason?: string) =>
    api.delete(`/users/${uuid}/permissions/${permissionUuid}`, {
      params: { effect, reason: reason || "Revoked by administrator" }
    }),

  // Roles
  roles: (page = 0, size = 20, search?: string, active?: boolean) =>
    api.get<Page<Role>>("/roles", {
      params: { page, size, sort: "name", direction: "ASC", search: search || undefined, active }
    }).then((response) => response.data),
  role: (uuid: string) => api.get<Role>(`/roles/${uuid}`).then((response) => response.data),
  roleUserCount: (uuid: string) =>
    api.get<{ activeUsers: number }>(`/roles/${uuid}/user-count`).then((response) => response.data),
  rolePermissions: (uuid: string) =>
    api.get<RolePermissionDetail[]>(`/roles/${uuid}/permissions`).then((response) => response.data),
  createRole: (body: { name: string; description?: string; permissionUuids?: string[] }) =>
    api.post<Role>("/roles", body).then((response) => response.data),
  updateRole: (uuid: string, body: { name: string; description?: string }) =>
    api.patch<Role>(`/roles/${uuid}`, body).then((response) => response.data),
  activateRole: (uuid: string) => api.post(`/roles/${uuid}/activate`),
  deactivateRole: (uuid: string) => api.post(`/roles/${uuid}/deactivate`),
  deleteRole: (uuid: string) => api.delete(`/roles/${uuid}`),
  assignRolePermissions: (uuid: string, permissionUuids: string[], reason?: string) =>
    api.post(`/roles/${uuid}/permissions`, { permissionUuids, reason: reason || undefined }),
  revokeRolePermission: (uuid: string, permissionUuid: string, reason?: string) =>
    api.delete(`/roles/${uuid}/permissions/${permissionUuid}`, {
      params: { reason: reason || "Revoked by administrator" }
    }),

  // Permissions
  permissions: (page = 0, size = 20, search?: string, active?: boolean) =>
    api.get<Page<Permission>>("/permissions", {
      params: { page, size, sort: "name", direction: "ASC", search: search || undefined, active }
    }).then((response) => response.data),
  permission: (uuid: string) => api.get<Permission>(`/permissions/${uuid}`).then((response) => response.data),
  permissionAssignmentCount: (uuid: string) =>
    api.get<{ activeAssignments: number }>(`/permissions/${uuid}/assignment-count`).then((response) => response.data),
  createPermission: (body: { resource: string; action: string; description?: string }) =>
    api.post<Permission>("/permissions", body).then((response) => response.data),
  updatePermission: (uuid: string, body: { resource: string; action: string; description?: string }) =>
    api.patch<Permission>(`/permissions/${uuid}`, body).then((response) => response.data),
  activatePermission: (uuid: string) => api.post(`/permissions/${uuid}/activate`),
  deactivatePermission: (uuid: string) => api.post(`/permissions/${uuid}/deactivate`),
  deletePermission: (uuid: string) => api.delete(`/permissions/${uuid}`),

  // OAuth2 Clients
  clients: (search?: string, enabled?: boolean) =>
    api.get<OAuthClient[]>("/clients", {
      params: { search: search || undefined, enabled }
    }).then((response) => response.data),
  client: (clientId: string) =>
    api.get<OAuthClient>(`/clients/${encodeURIComponent(clientId)}`).then((response) => response.data),
  createClient: (body: OAuthClientPayload) =>
    api.post<OAuthClient>("/clients", body).then((response) => response.data),
  updateClient: (clientId: string, body: OAuthClientPayload) =>
    api.put<OAuthClient>(`/clients/${encodeURIComponent(clientId)}`, body).then((response) => response.data),
  rotateClientSecret: (clientId: string) =>
    api.post<RotatedClientSecret>(`/clients/${encodeURIComponent(clientId)}/rotate-secret`).then((response) => response.data),
  enableClient: (clientId: string) =>
    api.post<OAuthClient>(`/clients/${encodeURIComponent(clientId)}/enable`).then((response) => response.data),
  disableClient: (clientId: string) =>
    api.post<OAuthClient>(`/clients/${encodeURIComponent(clientId)}/disable`).then((response) => response.data),
  deleteClient: (clientId: string) => api.delete(`/clients/${encodeURIComponent(clientId)}`),

  // Admin Overview, Sessions, Login History, Account Security
  adminOverview: () => api.get<AdminOverview>("/admin/overview").then((response) => response.data),
  adminUserSecurity: (userUuid: string) =>
    api.get<AdminUserSecurity>(`/admin/users/${userUuid}/security`).then((response) => response.data),
  adminSessions: (userUuid: string, status: "ALL" | "ACTIVE" | "REVOKED" | "EXPIRED" = "ALL") =>
    api.get<AdminSecuritySession[]>(`/admin/users/${userUuid}/sessions`, { params: { status } }).then((response) => response.data),
  adminRevokeSession: (userUuid: string, sessionId: string) =>
    api.delete(`/admin/users/${userUuid}/sessions/${sessionId}`),
  adminRevokeAllSessions: (userUuid: string) =>
    api.delete<{ revokedCount: number }>(`/admin/users/${userUuid}/sessions`).then((response) => response.data),
  adminLoginHistory: (
    userUuid: string,
    params?: { page?: number; size?: number; successful?: boolean; search?: string; from?: string; to?: string }
  ) =>
    api.get<Page<LoginAttempt>>(`/admin/users/${userUuid}/login-history`, {
      params: {
        page: params?.page ?? 0,
        size: params?.size ?? 10,
        successful: params?.successful,
        search: params?.search || undefined,
        from: params?.from || undefined,
        to: params?.to || undefined
      }
    }).then((response) => response.data),

  // Audit Logs
  auditLogs: (params?: {
    page?: number;
    size?: number;
    action?: string;
    targetType?: string;
    targetId?: string;
    actor?: string;
    outcome?: string;
    search?: string;
    from?: string;
    to?: string;
  }) =>
    api.get<Page<AuditLogEntry>>("/admin/audit-logs", {
      params: {
        page: params?.page ?? 0,
        size: params?.size ?? 20,
        action: params?.action || undefined,
        targetType: params?.targetType || undefined,
        targetId: params?.targetId || undefined,
        actor: params?.actor || undefined,
        outcome: params?.outcome || undefined,
        search: params?.search || undefined,
        from: params?.from || undefined,
        to: params?.to || undefined
      }
    }).then((response) => response.data),

  // System Configuration
  systemSettings: () => api.get<SystemSetting[]>("/admin/settings").then((response) => response.data),
  updateSystemSetting: (key: string, value: string) =>
    api.put<SystemSetting>(`/admin/settings/${encodeURIComponent(key)}`, { value }).then((response) => response.data)
};
