import { WebStorageStateStore } from "oidc-client-ts";

const authority = import.meta.env.VITE_OIDC_AUTHORITY || "http://localhost:9000";
const clientId = import.meta.env.VITE_OIDC_CLIENT_ID || "iam-react";
const applicationOrigin = import.meta.env.VITE_OIDC_APP_ORIGIN || window.location.origin;

export const OIDC_CONFIG = {
  authority,
  client_id: clientId,
  redirect_uri: import.meta.env.VITE_OIDC_REDIRECT_URI || `${applicationOrigin}/oidc/callback`,
  post_logout_redirect_uri: import.meta.env.VITE_OIDC_POST_LOGOUT_REDIRECT_URI || `${applicationOrigin}/login`,
  response_type: "code" as const,
  scope: import.meta.env.VITE_OIDC_SCOPE || "openid profile email phone address",
  automaticSilentRenew: true,
  includeIdTokenInSilentRenew: true,
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
  stateStore: new WebStorageStateStore({ store: window.sessionStorage }),
  onSigninCallback: () => window.history.replaceState({}, document.title, "/oidc/callback")
};

// oidc-client-ts uses this exact key for the WebStorageStateStore user record.
// The API interceptor reads the access token from the same record after PKCE.
export const OIDC_STORAGE_KEY = `oidc.user:${authority}:${clientId}`;
