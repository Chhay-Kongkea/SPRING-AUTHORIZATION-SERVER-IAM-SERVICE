import axios from "axios";
import { useEffect, useState } from "react";
import { useLocation, useNavigate, useSearchParams } from "react-router-dom";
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
import { Github, Chrome, Facebook } from "lucide-react";
import { User } from "oidc-client-ts";
import { OIDC_STORAGE_KEY } from "../../lib/constants";
import { AuthError } from "./guards";

export function LoginPage({ error }: { error?: string }) {
  const auth = useAuth();
  const location = useLocation();
  const { t } = useTranslation();
  const [showPassword, setShowPassword] = useState(false);
  const [loginError, setLoginError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const reason = new URLSearchParams(window.location.search).get("reason");
  const message = error ?? (reason === "session-expired" ? t("sessionExpired") : t("loginHint"));

  return (
    <div className="min-h-screen bg-slate-100 p-4 md:p-6 lg:grid lg:grid-cols-2 lg:gap-6">
      <section className="relative flex min-h-[290px] flex-col justify-between overflow-hidden rounded-3xl bg-gradient-to-br from-violet-950 via-violet-700 to-fuchsia-600 p-8 text-white shadow-xl lg:min-h-[calc(100vh-3rem)] lg:p-12">
        <div className="text-xl font-extrabold tracking-tight">{t("brand")}</div>
        <div className="relative max-w-lg py-10"><h2 className="mb-5 text-4xl font-extrabold tracking-tight md:text-5xl">{t("welcomeTitle")}</h2><p className="text-base leading-8 text-white/80">{t("welcomeText")}</p></div>
        <div className="text-xs text-white/60">© 2026 {t("brand")} · {t("allRightsReserved")}</div>
      </section>
      <section className="flex min-h-[calc(100vh-3rem)] items-center justify-center rounded-3xl bg-white p-6 shadow-xl md:p-12"><Card className="w-full max-w-md border-0 shadow-none"><CardHeader><h1 className="text-3xl font-extrabold tracking-tight">{t("signIn")}</h1><p className="text-sm leading-6 text-slate-500">{message}</p></CardHeader><CardContent>
        <Alert className="mb-5 border-violet-200 bg-violet-50 text-violet-900"><AlertDescription>{t("oidcNotice")}</AlertDescription></Alert>
        <form className="space-y-4" onSubmit={async (event) => {
          event.preventDefault();
          setLoginError("");
          setIsSubmitting(true);
          const form = new FormData(event.currentTarget);
          try {
            const result = await iamApi.token({
              username: String(form.get("username") ?? ""),
              password: String(form.get("password") ?? "")
            });
            const user = new User({
              access_token: result.accessToken,
              token_type: result.tokenType,
              expires_at: Math.floor(Date.now() / 1000) + result.expiresIn,
              scope: result.scope,
              profile: result.user as never,
              userState: { returnTo: location.state?.from ?? "/" }
            });
            sessionStorage.setItem(OIDC_STORAGE_KEY, user.toStorageString());
            const redirectUri = result.redirectUri?.startsWith("/")
              ? result.redirectUri
              : String(location.state?.from ?? "/");
            window.location.assign(redirectUri);
          } catch (cause) {
            setLoginError(axios.isAxiosError(cause) && cause.response?.status === 401
              ? t("invalidCredentials")
              : t("loginFailed"));
          } finally {
            setIsSubmitting(false);
          }
        }}>
          <div className="space-y-2"><Label htmlFor="login-username">{t("usernameOrEmail")}</Label><Input id="login-username" name="username" type="text" autoComplete="username" placeholder={t("usernamePlaceholder")} /></div>
          <div className="space-y-2"><Label htmlFor="login-password">{t("password")}</Label><div className="relative"><Input id="login-password" name="password" type={showPassword ? "text" : "password"} autoComplete="current-password" placeholder={t("passwordPlaceholder")} className="pr-20" /><button type="button" className="absolute right-2 top-1/2 -translate-y-1/2 rounded px-2 py-1 text-xs font-semibold text-slate-500 hover:bg-violet-50 hover:text-violet-700" onClick={() => setShowPassword((value) => !value)}>{showPassword ? t("hidePassword") : t("showPassword")}</button></div></div>
          {loginError && <p className="text-sm font-medium text-red-600">{loginError}</p>}
          <Button size="lg" type="submit" className="w-full" disabled={isSubmitting}>{isSubmitting ? t("redirecting") : t("signIn")}</Button>
        </form>
        <div className="my-6 flex items-center gap-3 text-xs font-semibold text-slate-400"><span className="h-px flex-1 bg-slate-200" />{t("orContinueWith")}<span className="h-px flex-1 bg-slate-200" /></div>
        <div className="grid gap-3 sm:grid-cols-3"><a className="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-200 text-sm font-semibold text-slate-700 hover:border-violet-300 hover:bg-violet-50" href="/oauth2/authorization/google"><Chrome size={17} />Google</a><a className="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-200 text-sm font-semibold text-slate-700 hover:border-violet-300 hover:bg-violet-50" href="/oauth2/authorization/github"><Github size={17} />GitHub</a><a className="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-200 text-sm font-semibold text-slate-700 hover:border-violet-300 hover:bg-violet-50" href="/oauth2/authorization/facebook"><Facebook size={17} />Facebook</a></div>
        <p className="mt-6 text-center text-sm text-slate-500">{t("noAccount")} <a className="font-bold text-violet-700 hover:underline" href="/register">{t("createAccount")}</a></p>
      </CardContent></Card></section>
    </div>
  );
}

export function SocialCallbackPage() {
  const navigate = useNavigate();
  const [error, setError] = useState<string>();
  useEffect(() => {
    void iamApi.sessionToken().then((result) => {
      const user = new User({ access_token: result.accessToken, token_type: result.tokenType,
        expires_at: Math.floor(Date.now() / 1000) + result.expiresIn, scope: result.scope, profile: result.user as never });
      sessionStorage.setItem(OIDC_STORAGE_KEY, user.toStorageString());
      navigate("/dashboard", { replace: true });
    }).catch(() => setError("Unable to complete social sign in."));
  }, [navigate]);
  return error ? <AuthError error={error} /> : <div className="app-loading" role="status">Completing sign in…</div>;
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
  return <div className="login"><form className="card login-card" method="post" action="/auth/telegram/email"><h1>Complete Telegram sign in</h1><p className="muted">Verify your email to finish creating your account.</p>{error && <p className="text-error">{error}</p>}<input type="hidden" name="token" value={token} /><label>Email<input className="input" name="email" type="email" required /></label><button className="button" type="submit">Continue</button></form></div>;
}

export function TelegramVerificationSentPage() {
  return <div className="login"><div className="card login-card"><h1>Verification email sent</h1><p className="muted">Check your email, then use the verification link to finish signing in.</p><a className="button" href="/login">Back to login</a></div></div>;
}
