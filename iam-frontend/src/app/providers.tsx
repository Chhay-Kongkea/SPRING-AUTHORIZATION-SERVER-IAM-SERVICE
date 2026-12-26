import { useEffect, type PropsWithChildren } from "react";
import { QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter } from "react-router-dom";
import { AuthProvider } from "react-oidc-context";
import { Toaster } from "sonner";
import { queryClient } from "./query-client";
import { OIDC_CONFIG } from "../lib/constants";
import { toast } from "sonner";
import { useAuth } from "react-oidc-context";

function AuthLifecycle() {
  const auth = useAuth();

  useEffect(() => {
    const expireSession = () => {
      void auth.removeUser().finally(() => {
        if (window.location.pathname !== "/login") window.location.assign("/login?reason=session-expired");
      });
    };
    const showForbidden = () => toast.error("You do not have permission to perform that action.");
    const removeExpired = auth.events.addAccessTokenExpired(expireSession);
    const removeRenewError = auth.events.addSilentRenewError(expireSession);
    window.addEventListener("iam:session-expired", expireSession);
    window.addEventListener("iam:forbidden", showForbidden);
    return () => {
      removeExpired();
      removeRenewError();
      window.removeEventListener("iam:session-expired", expireSession);
      window.removeEventListener("iam:forbidden", showForbidden);
    };
  }, [auth]);

  return null;
}

export function AppProviders({ children }: PropsWithChildren) {
  return (
    <AuthProvider {...OIDC_CONFIG}>
      <AuthLifecycle />
      <QueryClientProvider client={queryClient}>
        <BrowserRouter>
          {children}
          <Toaster position="top-right" richColors closeButton />
        </BrowserRouter>
      </QueryClientProvider>
    </AuthProvider>
  );
}
