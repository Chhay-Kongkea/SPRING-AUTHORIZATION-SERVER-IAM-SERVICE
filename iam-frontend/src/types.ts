export type Page<T> = {
  content: T[];
  page: { number: number; size: number; totalElements: number; totalPages: number };
};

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
  roles: Array<{ uuid: string; name: string }>;
  createdAt: string;
  updatedAt: string;
};

export type Identity = {
  uuid: string;
  provider: string;
  email?: string;
  displayName?: string;
  linkedAt: string;
};

export type Role = { uuid: string; name: string; active: boolean };
export type Permission = { uuid: string; name: string; resource: string; action: string; active: boolean };

export type SecuritySession = {
  sessionId: string;
  createdAt: string;
  lastActivityAt: string;
  expiresAt: string;
  ipAddress: string;
  userAgent?: string;
  current: boolean;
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
export type OAuthClient = { id: string; clientId: string; clientName: string; redirectUris: string[]; postLogoutRedirectUris: string[]; grantTypes: string[]; scopes: string[]; authenticationMethod: string };
export type AdminOverview = { totalUsers: number; activeUsers: number; disabledUsers: number; totalRoles: number; totalPermissions: number; totalClients: number; recentActivity: Array<{ eventType: string; description: string; occurredAt: string }> };
