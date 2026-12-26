import { useEffect } from "react";
import { useTranslation } from "react-i18next";
import { Navigate, NavLink, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { LayoutDashboard, Link2, LockKeyhole, LogOut, Menu, ShieldCheck, UserCircle, Users, KeyRound } from "lucide-react";
import { useUiStore } from "./store";
import { DashboardPage, ProfilePage, SecurityPage, LinkedAccountsPage, ConnectedApplicationsPage, ClientsPage, UsersPage, RolesPage, PermissionsPage, NotFoundPage } from "./pages";
import { ConsentPage, LoginPage, RegisterPage, TelegramEmailPage, TelegramVerificationSentPage } from "./features/auth/AuthPages";
import { AuthCallbackPage, AuthError, ForbiddenPage, PublicOnly, RequireAuth, RequireAuthority } from "./features/auth/guards";
import { hasAnyAuthority } from "./lib/permissions";
import { AccountActivityPage, DeactivationPage, ProfilePage as SelfServiceProfilePage } from "./features/account/SelfServicePages";

function Layout() {
  const { t, i18n } = useTranslation();
  const auth = useAuth();
  const { language, setLanguage } = useUiStore();
  const isAdmin = hasAnyAuthority(auth.user, ["ROLE_ADMIN", "user:read"]);
  const nav: Array<[string, string, typeof LayoutDashboard]> = [
    ["/dashboard", t("dashboard"), LayoutDashboard],
    ["/profile", t("profile"), UserCircle],
    ["/security", t("security"), LockKeyhole],
    ["/activity", t("accountActivity"), ShieldCheck],
    ["/deactivation", t("deactivation"), LockKeyhole],
    ["/linked-accounts", t("linkedAccounts"), Link2],
    ["/connected-apps", "Connected apps", Link2]
  ];
  if (isAdmin) nav.push(["/admin/users", t("users"), Users], ["/admin/roles", t("roles"), ShieldCheck], ["/admin/permissions", t("permissions"), KeyRound], ["/admin/clients", "Clients", KeyRound]);
  useEffect(() => { void i18n.changeLanguage(language); }, [i18n, language]);
  return <div className="app-shell">
    <aside className="sidebar"><div className="brand">{t("brand")}</div><nav>{nav.map(([to, label, Icon]) => <NavLink className="nav-link" to={to} end={to === "/"} key={to}><Icon size={18} /><span>{label}</span></NavLink>)}</nav></aside>
    <main className="main"><header className="topbar"><button className="button secondary" onClick={() => setLanguage(language === "en" ? "km" : "en")}>{language === "en" ? "ខ្មែរ" : "English"}</button><button className="button secondary" onClick={() => void auth.signoutRedirect()}><LogOut size={16} /> {t("signOut")}</button></header><section className="content"><Routes><Route path="/" element={<DashboardPage />} /><Route path="/profile" element={<ProfilePage />} /><Route path="/security" element={<SecurityPage />} /><Route path="/linked-accounts" element={<LinkedAccountsPage />} /><Route path="/admin/users" element={<UsersPage />} /><Route path="/admin/roles" element={<RolesPage />} /><Route path="/admin/permissions" element={<PermissionsPage />} /><Route path="*" element={<NotFoundPage />} /></Routes></section></main>
  </div>;
}

export default function App() {
  const location = useLocation();
  const auth = useAuth();
  if (auth.error && location.pathname !== "/oidc/callback") return <AuthError error={auth.error.message} />;
  return <Routes>
    <Route path="/login" element={<PublicOnly><LoginPage /></PublicOnly>} />
    <Route path="/register" element={<PublicOnly><RegisterPage /></PublicOnly>} />
    <Route path="/telegram/email" element={<TelegramEmailPage />} />
    <Route path="/telegram/verification-sent" element={<TelegramVerificationSentPage />} />
    <Route path="/auth/telegram/email" element={<TelegramEmailPage />} />
    <Route path="/auth/telegram/verification-sent" element={<TelegramVerificationSentPage />} />
    <Route path="/oidc/callback" element={<AuthCallbackPage />} />
    <Route path="/oauth2/consent" element={<ConsentPage />} />
    <Route path="/dashboard" element={<RequireAuth><DashboardPage /></RequireAuth>} />
    <Route path="/forbidden" element={<RequireAuth><ForbiddenPage /></RequireAuth>} />
    <Route path="/profile" element={<RequireAuth><SelfServiceProfilePage /></RequireAuth>} />
    <Route path="/activity" element={<RequireAuth><AccountActivityPage /></RequireAuth>} />
    <Route path="/deactivation" element={<RequireAuth><DeactivationPage /></RequireAuth>} />
    <Route path="/connected-apps" element={<RequireAuth><ConnectedApplicationsPage /></RequireAuth>} />
    <Route path="/admin/clients" element={<RequireAuthority authorities={["ROLE_ADMIN"]}><ClientsPage /></RequireAuthority>} />
    <Route path="/*" element={<RequireAuth><Layout /></RequireAuth>} />
  </Routes>;
}
