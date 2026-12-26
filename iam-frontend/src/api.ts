import type {
  Identity,
  LoginAttempt,
  AccountActivity,
  AccountDeactivation,
  Page,
  Permission,
  Role,
  SecuritySession,
  User
} from "./types";
import axios from "axios";
import { http } from "./lib/axios";

export const api = http;

export const iamApi = {
  sessionToken: () => axios.get<{
    accessToken: string; tokenType: string; expiresIn: number; scope: string; user: Record<string, unknown>;
  }>("/auth/session-token", { withCredentials: true }).then((response) => response.data),
  token: (body: { username: string; password: string }) => api.post<{
    accessToken: string;
    tokenType: string;
    expiresIn: number;
    scope: string;
    user: Record<string, unknown>;
    redirectUri?: string;
  }>("/auth/token", body).then((response) => response.data),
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
  changePassword: (body: { currentPassword: string; newPassword: string; confirmPassword: string }) => api.put("/me/password", body),
  activity: (params?: { limit?: number; offset?: number; eventType?: string }) => api.get<AccountActivity[]>("/me/activity", { params }).then((response) => response.data),
  deactivationStatus: () => api.get<AccountDeactivation>("/me/deactivation").then((response) => response.data),
  requestDeactivation: (reason?: string) => api.post<AccountDeactivation>("/me/deactivation", { reason }).then((response) => response.data),
  identities: () => api.get<Identity[]>("/me/identities").then((response) => response.data),
  unlinkIdentity: (uuid: string) => api.delete(`/me/identities/${uuid}`),
  connectedApplications: () => api.get<import("./types").ConnectedApplication[]>("/me/apps").then((response) => response.data),
  revokeConnectedApplication: (clientId: string) => api.delete(`/me/apps/${encodeURIComponent(clientId)}`),
  sessions: () => api.get<SecuritySession[]>("/me/sessions").then((response) => response.data),
  revokeSession: (sessionId: string) => api.delete(`/me/sessions/${sessionId}`),
  revokeOtherSessions: () => api.post("/me/sessions/revoke-others"),
  revokeCurrentSession: () => api.post("/me/sessions/current/revoke"),
  loginHistory: (limit = 50) => api.get<LoginAttempt[]>("/me/login-history", { params: { limit } }).then((response) => response.data),
  users: (page = 0, size = 20) => api.get<Page<User>>("/users", { params: { page, size, sort: "createdAt", direction: "DESC" } }).then((response) => response.data),
  createUser: (body: Record<string, unknown>) => api.post<User>("/users", body).then((response) => response.data),
  roles: (page = 0, size = 20) => api.get<Page<Role>>("/roles", { params: { page, size, sort: "name", direction: "ASC" } }).then((response) => response.data),
  permissions: (page = 0, size = 20) => api.get<Page<Permission>>("/permissions", { params: { page, size, sort: "name", direction: "ASC" } }).then((response) => response.data),
  deleteUser: (uuid: string) => api.delete(`/users/${uuid}`),
  activateUser: (uuid: string) => api.post(`/users/${uuid}/enable`),
  deactivateUser: (uuid: string) => api.post(`/users/${uuid}/disable`),
  lockUser: (uuid: string) => api.post(`/users/${uuid}/lock`),
  unlockUser: (uuid: string) => api.post(`/users/${uuid}/unlock`)
  ,updateUser: (uuid: string, body: Record<string, unknown>) => api.patch<User>(`/users/${uuid}`, body).then((response) => response.data),
  resetUserPassword: (uuid: string, newPassword: string) => api.put(`/users/${uuid}/password`, { newPassword }),
  assignUserRoles: (uuid: string, roleUuids: string[]) => api.post(`/users/${uuid}/roles`, { roleUuids }),
  revokeUserRole: (uuid: string, roleUuid: string) => api.delete(`/users/${uuid}/roles/${roleUuid}`),
  assignUserPermissions: (uuid: string, permissionUuids: string[]) => api.post(`/users/${uuid}/permissions`, { permissionUuids }),
  revokeUserPermission: (uuid: string, permissionUuid: string) => api.delete(`/users/${uuid}/permissions/${permissionUuid}`),
  createRole: (body: { name: string; description?: string; permissionUuids?: string[] }) => api.post<Role>("/roles", body).then((response) => response.data),
  updateRole: (uuid: string, body: { name: string; description?: string }) => api.patch<Role>(`/roles/${uuid}`, body).then((response) => response.data),
  activateRole: (uuid: string) => api.post(`/roles/${uuid}/activate`),
  deactivateRole: (uuid: string) => api.post(`/roles/${uuid}/deactivate`),
  deleteRole: (uuid: string) => api.delete(`/roles/${uuid}`),
  createPermission: (body: { resource: string; action: string; description?: string }) => api.post<Permission>("/permissions", body).then((response) => response.data),
  updatePermission: (uuid: string, body: { resource: string; action: string; description?: string }) => api.patch<Permission>(`/permissions/${uuid}`, body).then((response) => response.data),
  activatePermission: (uuid: string) => api.post(`/permissions/${uuid}/activate`),
  deactivatePermission: (uuid: string) => api.post(`/permissions/${uuid}/deactivate`),
  deletePermission: (uuid: string) => api.delete(`/permissions/${uuid}`)
  ,clients: () => api.get<import("./types").OAuthClient[]>("/clients").then((response) => response.data),
  createClient: (body: Omit<import("./types").OAuthClient, "id"> & { clientSecret?: string }) => api.post<import("./types").OAuthClient>("/clients", body).then((response) => response.data),
  updateClient: (clientId: string, body: Omit<import("./types").OAuthClient, "id"> & { clientSecret?: string }) => api.put<import("./types").OAuthClient>(`/clients/${encodeURIComponent(clientId)}`, body).then((response) => response.data),
  deleteClient: (clientId: string) => api.delete(`/clients/${encodeURIComponent(clientId)}`)
  ,adminOverview: () => api.get<import("./types").AdminOverview>("/admin/overview").then((response) => response.data),
  adminSessions: (userUuid: string) => api.get<import("./types").SecuritySession[]>(`/admin/users/${userUuid}/sessions`).then((response) => response.data),
  adminLoginHistory: (userUuid: string) => api.get<import("./types").LoginAttempt[]>(`/admin/users/${userUuid}/login-history`).then((response) => response.data),
  adminRevokeSession: (userUuid: string, sessionId: string) => api.delete(`/admin/users/${userUuid}/sessions/${sessionId}`),
  adminRevokeAllSessions: (userUuid: string) => api.delete(`/admin/users/${userUuid}/sessions`)
};
