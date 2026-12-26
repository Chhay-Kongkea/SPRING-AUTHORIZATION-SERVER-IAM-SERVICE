import { useEffect } from "react";
import { useTranslation } from "react-i18next";
import { Navigate, NavLink, Route, Routes, useLocation } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import {
  FileText,
  KeyRound,
  LayoutDashboard,
  Link2,
  LockKeyhole,
  LogOut,
  Settings,
  ShieldCheck,
  UserCircle,
  Users
} from "lucide-react";
import { useUiStore } from "./store";
import {
  ConnectedApplicationsPage,
  DashboardPage,
  LinkedAccountsPage,
  NotFoundPage,
  SecurityPage
} from "./pages";
import { ConsentPage, LoginPage, RegisterPage, TelegramEmailPage, TelegramVerificationSentPage } from "./features/auth/AuthPages";
import { AuthCallbackPage, AuthError, ForbiddenPage, PublicOnly, RequireAuth, RequireAuthority } from "./features/auth/guards";
import { hasAnyAuthority } from "./lib/permissions";
import { AccountActivityPage, DeactivationPage, ProfilePage as SelfServiceProfilePage } from "./features/account/SelfServicePages";
import { UsersAdminPage } from "./features/admin/UsersAdminPage";
import { RolesAdminPage } from "./features/admin/RolesAdminPage";
import { PermissionsAdminPage } from "./features/admin/PermissionsAdminPage";
import { ClientsAdminPage } from "./features/admin/ClientsAdminPage";
import { AuditLogsPage } from "./features/admin/AuditLogsPage";
import { SettingsPage } from "./features/admin/SettingsPage";

function Layout() {
  const { t, i18n } = useTranslation();
  const auth = useAuth();
  const { language, setLanguage } = useUiStore();
  const canReadUsers = hasAnyAuthority(auth.user, ["ROLE_ADMIN", "user:read"]);
  const canReadRoles = hasAnyAuthority(auth.user, ["ROLE_ADMIN", "role:read"]);
  const canReadPermissions = hasAnyAuthority(auth.user, ["ROLE_ADMIN", "permission:read"]);
  const isAdmin = hasAnyAuthority(auth.user, ["ROLE_ADMIN"]);

  const nav: Array<[string, string, typeof LayoutDashboard]> = [
    ["/dashboard", t("dashboard"), LayoutDashboard],
    ["/profile", t("profile"), UserCircle],
    ["/security", t("security"), LockKeyhole],
    ["/activity", t("accountActivity"), ShieldCheck],
    ["/deactivation", t("deactivation"), LockKeyhole],
    ["/linked-accounts", t("linkedAccounts"), Link2],
    ["/connected-apps", "Connected apps", Link2]
  ];
  if (canReadUsers) nav.push(["/admin/users", t("users"), Users]);
  if (canReadRoles) nav.push(["/admin/roles", t("roles"), ShieldCheck]);
  if (canReadPermissions) nav.push(["/admin/permissions", t("permissions"), KeyRound]);
  if (isAdmin) {
    nav.push(
      ["/admin/clients", "Clients", KeyRound],
      ["/admin/audit-logs", "Audit logs", FileText],
      ["/admin/settings", "Settings", Settings]
    );
  }

  useEffect(() => { void i18n.changeLanguage(language); }, [i18n, language]);

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">{t("brand")}</div>
        <nav>
          {nav.map(([to, label, Icon]) => (
            <NavLink className="nav-link" to={to} end={to === "/dashboard"} key={to}>
              <Icon size={18} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>
      </aside>
      <main className="main">
        <header className="topbar">
          <button className="button secondary sm" onClick={() => setLanguage(language === "en" ? "km" : "en")}>
            {language === "en" ? "ខ្មែរ" : "English"}
          </button>
          <button className="button secondary sm" onClick={() => void auth.signoutRedirect()}>
            <LogOut size={16} /> {t("signOut")}
          </button>
        </header>
        <section className="content">
          <Routes>
            <Route path="/" element={<Navigate to="/dashboard" replace />} />
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/profile" element={<SelfServiceProfilePage />} />
            <Route path="/security" element={<SecurityPage />} />
            <Route path="/activity" element={<AccountActivityPage />} />
            <Route path="/deactivation" element={<DeactivationPage />} />
            <Route path="/linked-accounts" element={<LinkedAccountsPage />} />
            <Route path="/connected-apps" element={<ConnectedApplicationsPage />} />
            <Route path="/forbidden" element={<ForbiddenPage />} />
            <Route path="/admin/users" element={<RequireAuthority authorities={["ROLE_ADMIN", "user:read"]}><UsersAdminPage /></RequireAuthority>} />
            <Route path="/admin/roles" element={<RequireAuthority authorities={["ROLE_ADMIN", "role:read"]}><RolesAdminPage /></RequireAuthority>} />
            <Route path="/admin/permissions" element={<RequireAuthority authorities={["ROLE_ADMIN", "permission:read"]}><PermissionsAdminPage /></RequireAuthority>} />
            <Route path="/admin/clients" element={<RequireAuthority authorities={["ROLE_ADMIN"]}><ClientsAdminPage /></RequireAuthority>} />
            <Route path="/admin/audit-logs" element={<RequireAuthority authorities={["ROLE_ADMIN"]}><AuditLogsPage /></RequireAuthority>} />
            <Route path="/admin/settings" element={<RequireAuthority authorities={["ROLE_ADMIN"]}><SettingsPage /></RequireAuthority>} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </section>
      </main>
    </div>
  );
}

export default function App() {
  const location = useLocation();
  const auth = useAuth();
  if (auth.error && location.pathname !== "/oidc/callback") return <AuthError error={auth.error.message} />;
  return (
    <Routes>
      <Route path="/login" element={<PublicOnly><LoginPage /></PublicOnly>} />
      <Route path="/register" element={<PublicOnly><RegisterPage /></PublicOnly>} />
      <Route path="/telegram/email" element={<TelegramEmailPage />} />
      <Route path="/telegram/verification-sent" element={<TelegramVerificationSentPage />} />
      <Route path="/auth/telegram/email" element={<TelegramEmailPage />} />
      <Route path="/auth/telegram/verification-sent" element={<TelegramVerificationSentPage />} />
      <Route path="/oidc/callback" element={<AuthCallbackPage />} />
      <Route path="/oauth2/consent" element={<ConsentPage />} />
      <Route path="/*" element={<RequireAuth><Layout /></RequireAuth>} />
    </Routes>
  );
}
