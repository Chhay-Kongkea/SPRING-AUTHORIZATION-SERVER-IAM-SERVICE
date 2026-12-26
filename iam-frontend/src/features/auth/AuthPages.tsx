import axios from "axios";
import { useCallback, useEffect, useState } from "react";
import { useLocation, useSearchParams } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { useTranslation } from "react-i18next";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { iamApi } from "../../api";
import { Alert, AlertDescription } from "../../components/ui/alert";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader } from "../../components/ui/card";
import { Input } from "../../components/ui/input";
import { Label } from "../../components/ui/label";
import { fetchCsrfToken, type CsrfTokenPayload } from "./csrf";

function useCsrfToken(enabled: boolean, refreshKey = "") {
  const [csrf, setCsrf] = useState<CsrfTokenPayload | null>(null);
  const [loading, setLoading] = useState(enabled);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    if (!enabled) return;
    setLoading(true);
    setError("");
    try {
      const payload = await fetchCsrfToken();
      setCsrf(payload);
    } catch {
      setCsrf(null);
      setError("Unable to initialize secure sign in. Please refresh and try again.");
    } finally {
      setLoading(false);
    }
  }, [enabled]);

  useEffect(() => {
    if (enabled) {
      void load();
    }
  }, [enabled, refreshKey, load]);

  return { csrf, loading, error, reload: load };
}

export function LoginPage({ error }: { error?: string }) {
  const auth = useAuth();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const { t } = useTranslation();
  const [loginError, setLoginError] = useState("");
  const reason = searchParams.get("reason");
  const authorizationLogin = searchParams.get("authorize") === "true";
  const hasAuthError = searchParams.has("error");
  const { csrf, loading: csrfLoading, error: csrfError, reload: reloadCsrf } = useCsrfToken(
    authorizationLogin,
    `${location.search}`
  );
  const message = error ?? (reason === "session-expired" ? t("sessionExpired") : t("loginHint"));
  const isSubmitting = auth.activeNavigator === "signinRedirect";

  const startSignIn = () => {
    setLoginError("");
    void auth.signinRedirect({
      state: { returnTo: location.state?.from ?? "/dashboard" }
    }).catch(() => setLoginError("Unable to start sign in."));
  };

  const submitCredentials = (event: React.FormEvent<HTMLFormElement>) => {
    setLoginError("");
    if (!csrf?.token) {
      event.preventDefault();
      setLoginError("Security token is still initializing. Please try again.");
      void reloadCsrf();
    }
  };

  const displayError = loginError || csrfError;

  return (
    <div className="min-h-screen bg-slate-100 p-4 md:p-6 lg:grid lg:grid-cols-2 lg:gap-6">
      <section className="relative flex min-h-[290px] flex-col justify-between overflow-hidden rounded-3xl bg-gradient-to-br from-violet-950 via-violet-700 to-fuchsia-600 p-8 text-white shadow-xl lg:min-h-[calc(100vh-3rem)] lg:p-12">
        <div className="text-xl font-extrabold tracking-tight">{t("brand")}</div>
        <div className="relative max-w-lg py-10"><h2 className="mb-5 text-4xl font-extrabold tracking-tight md:text-5xl">{t("welcomeTitle")}</h2><p className="text-base leading-8 text-white/80">{t("welcomeText")}</p></div>
        <div className="text-xs text-white/60">© 2026 {t("brand")} · {t("allRightsReserved")}</div>
      </section>
      <section className="flex min-h-[calc(100vh-3rem)] items-center justify-center rounded-3xl bg-white p-6 shadow-xl md:p-12"><Card className="w-full max-w-md border-0 shadow-none"><CardHeader><h1 className="text-3xl font-extrabold tracking-tight">{t("signIn")}</h1><p className="text-sm leading-6 text-slate-500">{message}</p></CardHeader><CardContent>
        <Alert className="mb-5 border-violet-200 bg-violet-50 text-violet-900"><AlertDescription>{t("oidcNotice")}</AlertDescription></Alert>
        {authorizationLogin ? <form className="space-y-4" method="post" action="/login" onSubmit={submitCredentials}>
          {csrf && <input type="hidden" name={csrf.parameterName} value={csrf.token} />}
          <div className="space-y-2"><Label htmlFor="login-username">{t("usernameOrEmail")}</Label><Input id="login-username" name="username" type="text" autoComplete="username" required /></div>
          <div className="space-y-2"><Label htmlFor="login-password">{t("password")}</Label><Input id="login-password" name="password" type="password" autoComplete="current-password" required /></div>
          {hasAuthError && <p className="text-sm font-medium text-red-600">{t("invalidCredentials")}</p>}
          {displayError && <p className="text-sm font-medium text-red-600">{displayError}</p>}
          <Button size="lg" type="submit" className="w-full" disabled={csrfLoading || !csrf?.token}>{csrfLoading ? t("loading") : t("signIn")}</Button>
        </form> : <div className="space-y-4">
          {loginError && <p className="text-sm font-medium text-red-600">{loginError}</p>}
          <Button size="lg" type="button" className="w-full" disabled={auth.isLoading || Boolean(auth.activeNavigator)} onClick={startSignIn}>{isSubmitting ? t("redirecting") : t("signIn")}</Button>
        </div>}
        <p className="mt-6 text-center text-sm text-slate-500">{t("noAccount")} <a className="font-bold text-violet-700 hover:underline" href="/register">{t("createAccount")}</a></p>
      </CardContent></Card></section>
    </div>
  );
}

export function ConsentPage() {
  const [searchParams] = useSearchParams();
  const clientId = searchParams.get("client_id") ?? "";
  const state = searchParams.get("state") ?? "";
  const scopes = (searchParams.get("scope") ?? "").split(/\s+/).filter(Boolean);
  const { csrf, loading: csrfLoading, error: csrfError, reload: reloadCsrf } = useCsrfToken(true);
  const [error, setError] = useState("");

  const submitConsent = (allow: boolean) => {
    setError("");
    if (!csrf?.token) {
      setError("Unable to continue securely. Please try again.");
      void reloadCsrf();
      return;
    }
    const form = document.createElement("form");
    form.method = "post";
    form.action = "/oauth2/authorize";
    const add = (name: string, value: string) => {
      const input = document.createElement("input");
      input.type = "hidden";
      input.name = name;
      input.value = value;
      form.appendChild(input);
    };
    add(csrf.parameterName, csrf.token);
    add("client_id", clientId);
    add("state", state);
    if (allow) scopes.forEach((scope) => add("scope", scope));
    document.body.appendChild(form);
    HTMLFormElement.prototype.submit.call(form);
  };

  const displayError = error || csrfError;

  return <div className="min-h-screen bg-slate-100 p-4 md:p-6"><Card className="mx-auto mt-12 max-w-xl"><CardHeader><h1 className="text-2xl font-extrabold">Authorize application</h1><p className="text-sm text-slate-500">{clientId} is requesting access to your IAM account.</p></CardHeader><CardContent>
    <ul className="mb-6 list-disc space-y-2 pl-5 text-sm text-slate-700">{scopes.map((scope) => <li key={scope}>{scope}</li>)}</ul>
    {displayError && <p className="mb-4 text-sm font-medium text-red-600">{displayError}</p>}
    <div className="flex gap-3"><Button type="button" disabled={csrfLoading || !csrf?.token} onClick={() => submitConsent(true)}>Allow</Button><Button type="button" variant="outline" disabled={csrfLoading || !csrf?.token} onClick={() => submitConsent(false)}>Cancel</Button></div>
  </CardContent></Card></div>;
}

const registrationSchema = z.object({
  username: z.string().trim().min(3).max(50),
  email: z.string().trim().email(),
  givenName: z.string().trim().min(1).max(100),
  familyName: z.string().trim().min(1).max(100),
  password: z.string().regex(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{12,128}$/),
  confirmPassword: z.string(),
  locale: z.enum(["en", "km"])
}).refine((value) => value.password === value.confirmPassword, { path: ["confirmPassword"], message: "Passwords do not match" });

type Registration = z.infer<typeof registrationSchema>;
const fields: Array<[keyof Registration, string, string]> = [["username", "Username", "text"], ["email", "Email", "email"], ["givenName", "Given name", "text"], ["familyName", "Family name", "text"], ["password", "Password", "password"], ["confirmPassword", "Confirm password", "password"]];

export function RegisterPage() {
  const { t, i18n } = useTranslation();
  const [error, setError] = useState("");
  const form = useForm<Registration>({ resolver: zodResolver(registrationSchema), defaultValues: { locale: i18n.language === "km" ? "km" : "en" } });
  const submit = async (values: Registration) => {
    setError("");
    try {
      await iamApi.register(values);
      window.location.assign("/login?registered");
    } catch (cause: unknown) {
      setError(axios.isAxiosError(cause) ? (cause.response?.data?.detail ?? t("registrationFailed")) : t("registrationFailed"));
    }
  };
  return (
    <div className="min-h-screen bg-slate-100 p-4 md:p-6 lg:grid lg:grid-cols-2 lg:gap-6">
      <section className="relative flex min-h-[290px] flex-col justify-between overflow-hidden rounded-3xl bg-gradient-to-br from-violet-950 via-violet-700 to-fuchsia-600 p-8 text-white shadow-xl lg:min-h-[calc(100vh-3rem)] lg:p-12"><div className="text-xl font-extrabold">{t("brand")}</div><div className="max-w-lg py-10"><h2 className="mb-5 text-4xl font-extrabold tracking-tight md:text-5xl">{t("createAccount")}</h2><p className="leading-8 text-white/80">{t("registerWelcomeText")}</p></div><div className="text-xs text-white/60">© 2026 {t("brand")} · {t("allRightsReserved")}</div></section>
      <section className="flex min-h-[calc(100vh-3rem)] items-center justify-center rounded-3xl bg-white p-6 shadow-xl md:p-12"><Card className="w-full max-w-md border-0 shadow-none"><CardHeader><h1 className="text-3xl font-extrabold tracking-tight">{t("createAccount")}</h1><p className="text-sm text-slate-500">{t("registerHint")}</p></CardHeader><CardContent>
        {error && <Alert variant="destructive" className="mb-5"><AlertDescription>{error}</AlertDescription></Alert>}
        <form className="space-y-4" onSubmit={form.handleSubmit(submit)} noValidate>
          {fields.map(([field, label, type]) => <div className="space-y-2" key={field}><Label htmlFor={field}>{label}</Label><Input id={field} type={type} autoComplete={type === "password" ? "new-password" : field === "email" ? "email" : field === "username" ? "username" : "given-name"} {...form.register(field)} />{form.formState.errors[field] && <p className="text-xs font-medium text-red-600">{form.formState.errors[field]?.message}</p>}</div>)}
          <div className="space-y-2"><Label htmlFor="locale">{t("language")}</Label><select id="locale" className="flex h-11 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-sm outline-none focus:border-violet-500 focus:ring-4 focus:ring-violet-100" {...form.register("locale")}><option value="en">English</option><option value="km">ខ្មែរ</option></select></div>
          <Button size="lg" type="submit" className="w-full" disabled={form.formState.isSubmitting}>{form.formState.isSubmitting ? t("saving") : t("createAccount")}</Button>
        </form><p className="mt-6 text-center text-sm text-slate-500">{t("alreadyHaveAccount")} <a className="font-bold text-violet-700 hover:underline" href="/login">{t("signIn")}</a></p>
      </CardContent></Card></section>
    </div>
  );
}

export function TelegramEmailPage() {
  const [params] = useSearchParams();
  const token = params.get("token") ?? "";
  const error = params.get("error");
  const { csrf, loading: csrfLoading, error: csrfError, reload: reloadCsrf } = useCsrfToken(true);
  const [submitError, setSubmitError] = useState("");
  const displayError = error || submitError || csrfError;
  return (
    <div className="login">
      <form
        className="card login-card"
        method="post"
        action="/auth/telegram/email"
        onSubmit={(event) => {
          setSubmitError("");
          if (!csrf?.token) {
            event.preventDefault();
            setSubmitError("Security token is still initializing. Please try again.");
            void reloadCsrf();
          }
        }}
      >
        <h1>Complete Telegram sign in</h1>
        <p className="muted">Verify your email to finish creating your account.</p>
        {displayError && <p className="text-error">{displayError}</p>}
        {csrf && <input type="hidden" name={csrf.parameterName} value={csrf.token} />}
        <input type="hidden" name="token" value={token} />
        <label>Email<input className="input" name="email" type="email" required /></label>
        <button className="button" type="submit" disabled={csrfLoading || !csrf?.token}>Continue</button>
      </form>
    </div>
  );
}

export function TelegramVerificationSentPage() {
  return <div className="login"><div className="card login-card"><h1>Verification email sent</h1><p className="muted">Check your email, then use the verification link to finish signing in.</p><a className="button" href="/login">Back to login</a></div></div>;
}
