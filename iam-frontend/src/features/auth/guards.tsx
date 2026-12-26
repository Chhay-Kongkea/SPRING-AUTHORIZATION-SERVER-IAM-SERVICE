import type { PropsWithChildren } from "react";
import { useEffect } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { getAuthorities, hasAnyAuthority } from "../../lib/permissions";

export function RequireAuth({ children }: PropsWithChildren) {
  const auth = useAuth();
  const location = useLocation();

  if (auth.isLoading) return <div className="app-loading" role="status">Loading…</div>;
  if (auth.error) return <AuthError error={auth.error.message} />;
  if (!auth.isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: `${location.pathname}${location.search}` }} />;
  }
  return <>{children}</>;
}

export function PublicOnly({ children }: PropsWithChildren) {
  const auth = useAuth();
  if (auth.isLoading) return <div className="app-loading" role="status">Loading…</div>;
  if (auth.isAuthenticated) return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}

export function RequireAuthority({ authorities, children }: PropsWithChildren<{ authorities: string[] }>) {
  const auth = useAuth();
  if (!hasAnyAuthority(auth.user, authorities)) return <ForbiddenPage />;
  return <>{children}</>;
}

export function AuthCallbackPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  useEffect(() => {
    if (!auth.isLoading && auth.isAuthenticated) {
      const state = auth.user?.state as { returnTo?: string } | undefined;
      const returnTo = state?.returnTo?.startsWith("/") && state.returnTo !== "/login"
        ? state.returnTo
        : "/dashboard";
      navigate(returnTo, { replace: true });
    }
  }, [auth.isAuthenticated, auth.isLoading, auth.user, navigate]);

  if (auth.error) return <AuthError error={auth.error.message} />;
  return <div className="app-loading" role="status">Completing sign in…</div>;
}

export function AuthError({ error }: { error: string }) {
  return <div className="login"><div className="card login-card"><h1>Authentication error</h1><p className="muted">{error}</p><a className="button" href="/login">Try again</a></div></div>;
}

export function ForbiddenPage() {
  const location = useLocation();
  const authorities = getAuthorities(useAuth().user);
  return <div className="card"><h1>Access denied</h1><p className="muted">You do not have permission to access {location.pathname}.</p><p className="muted">Authorities: {authorities.join(", ") || "none"}</p></div>;
}
