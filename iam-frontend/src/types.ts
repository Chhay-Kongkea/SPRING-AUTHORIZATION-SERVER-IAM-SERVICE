export type Page<T> = {
  content: T[];
  page: { number: number; size: number; totalElements: number; totalPages: number };
};

export type RoleRef = { uuid: string; name: string };

export type User = {
  uuid: string;
  username: string;
  email: string;
  emailVerified: boolean;
  name: string;
  phoneNumber?: string;
  pictureUrl?: string;
  locale: string;
  enabled: boolean;
  locked?: boolean;
  roles: RoleRef[];
  createdAt?: string;
  updatedAt?: string;
};

export type UserAuthorities = {
  userId: string;
  roles: string[];
  permissions: string[];
  roleDerivedPermissions: string[];
  roleGrants: Array<{ uuid: string; name: string; expiresAt?: string | null }>;
  directPermissions: Array<{ uuid: string; name: string; effect: "GRANT" | "DENY"; expiresAt?: string | null }>;
};

export type Identity = {
  uuid: string;
  provider: string;
  email?: string;
  displayName?: string;
  linkedAt: string;
};

export type Role = {
  uuid: string;
  name: string;
  description?: string | null;
  system?: boolean;
  active: boolean;
  permissions?: string[];
  createdAt?: string;
};

export type RolePermissionDetail = {
  uuid: string;
  name: string;
  resource: string;
  action: string;
  description?: string | null;
  active: boolean;
  assignedAt: string;
  expiresAt?: string | null;
  reason?: string | null;
};

export type Permission = {
  uuid: string;
  name: string;
  resource: string;
  action: string;
  description?: string | null;
  system?: boolean;
  active: boolean;
  createdAt?: string;
};

export type SecuritySession = {
  sessionId: string;
  createdAt: string;
  lastActivityAt: string;
  expiresAt: string;
  ipAddress: string;
  userAgent?: string;
  current: boolean;
};

export type AdminSecuritySession = {
  sessionId: string;
  status: "ACTIVE" | "REVOKED" | "EXPIRED";
  createdAt: string;
  lastActivityAt: string;
  expiresAt: string;
  ipAddress?: string | null;
  userAgent?: string | null;
};

export type AdminUserSecurity = {
  userUuid: string;
  username: string;
  email: string;
  emailVerified: boolean;
  enabled: boolean;
  locked: boolean;
  accountExpired: boolean;
  credentialsExpired: boolean;
  failedLoginAttempts: number;
  lastLoginAt?: string | null;
  passwordChangedAt?: string | null;
  activeSessionCount: number;
  linkedIdentityCount: number;
  linkedProviders: string[];
  deactivationRequest?: { status: string; reason?: string | null; requestedAt: string } | null;
};

export type LoginAttempt = {
  successful: boolean;
  occurredAt: string;
  ipAddress?: string;
  userAgent?: string;
  failureReason?: string;
};

export type AccountActivity = { id: string; eventType: string; description: string; occurredAt: string };
export type AccountDeactivation = { id: string; status: string; reason?: string; requestedAt: string } | null;
export type ConnectedApplication = { id: string; name: string; scopes: string };

export type OAuthClient = {
  id: string;
  clientId: string;
  clientName: string;
  description?: string | null;
  enabled: boolean;
  protectedClient: boolean;
  hasSecret: boolean;
  clientSecretExpiresAt?: string | null;
  authenticationMethod: string;
  authenticationMethods: string[];
  grantTypes: string[];
  redirectUris: string[];
  postLogoutRedirectUris: string[];
  scopes: string[];
  requireProofKey: boolean;
  requireAuthorizationConsent: boolean;
  accessTokenTtlSeconds: number;
  refreshTokenTtlSeconds: number;
  issuedAt?: string | null;
  updatedAt?: string | null;
};

export type OAuthClientPayload = {
  clientId?: string;
  clientName: string;
  description?: string;
  clientSecret?: string;
  enabled?: boolean;
  authenticationMethods: string[];
  grantTypes: string[];
  redirectUris: string[];
  postLogoutRedirectUris: string[];
  scopes: string[];
  requireProofKey?: boolean;
  requireAuthorizationConsent?: boolean;
  accessTokenTtlSeconds?: number;
  refreshTokenTtlSeconds?: number;
};

export type RotatedClientSecret = {
  clientId: string;
  clientSecret: string;
  rotatedAt: string;
};

export type AuditLogEntry = {
  id: string;
  actorId: string;
  actorUsername?: string | null;
  action: string;
  targetType: string;
  targetId?: string | null;
  targetName?: string | null;
  outcome: "SUCCESS" | "FAILURE" | "DENIED";
  ipAddress?: string | null;
  userAgent?: string | null;
  metadata?: string | null;
  occurredAt: string;
};

export type SystemSetting = {
  key: string;
  category: string;
  label: string;
  description: string;
  valueType: "STRING" | "INTEGER" | "BOOLEAN" | "EMAIL" | "LOCALE";
  value: string;
  defaultValue: string;
  updatedAt: string;
  updatedBy: string;
};

export type AdminOverview = {
  totalUsers: number;
  activeUsers: number;
  disabledUsers: number;
  totalRoles: number;
  totalPermissions: number;
  totalClients: number;
  recentActivity: Array<{ eventType: string; description: string; occurredAt: string }>;
};
