// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AuditLogsPage } from "./AuditLogsPage";
import { ClientsAdminPage } from "./ClientsAdminPage";
import { SettingsPage } from "./SettingsPage";

vi.mock("../../api", () => ({
  iamApi: {
    auditLogs: vi.fn(),
    clients: vi.fn(),
    systemSettings: vi.fn(),
    updateSystemSetting: vi.fn(),
    enableClient: vi.fn(),
    disableClient: vi.fn(),
    deleteClient: vi.fn(),
    rotateClientSecret: vi.fn()
  }
}));

import { iamApi } from "../../api";

function renderWithQuery(ui: React.ReactElement) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>);
}

describe("Phase 5 Admin Management Pages", () => {
  beforeEach(() => {
    vi.mocked(iamApi.auditLogs).mockResolvedValue({
      content: [
        {
          id: "evt-1",
          actorId: "admin-1",
          actorUsername: "admin",
          action: "ROLE_CREATED",
          targetType: "ROLE",
          targetId: "r-1",
          targetName: "AUDITOR",
          outcome: "SUCCESS",
          ipAddress: "127.0.0.1",
          occurredAt: "2026-12-26T10:00:00Z"
        }
      ],
      page: { number: 0, size: 15, totalElements: 1, totalPages: 1 }
    });

    vi.mocked(iamApi.clients).mockResolvedValue([
      {
        id: "c-1",
        clientId: "iam-react",
        clientName: "IAM React Application",
        description: "Primary React SPA",
        enabled: true,
        protectedClient: true,
        hasSecret: false,
        authenticationMethod: "none",
        authenticationMethods: ["none"],
        grantTypes: ["authorization_code", "refresh_token"],
        redirectUris: ["http://localhost:9000/oidc/callback"],
        postLogoutRedirectUris: ["http://localhost:9000/login"],
        scopes: ["openid", "profile", "email"],
        requireProofKey: true,
        requireAuthorizationConsent: true,
        accessTokenTtlSeconds: 300,
        refreshTokenTtlSeconds: 86400
      }
    ]);

    vi.mocked(iamApi.systemSettings).mockResolvedValue([
      {
        key: "auth.registration_enabled",
        category: "authentication",
        label: "Self-service registration",
        description: "Allow new users to register.",
        valueType: "BOOLEAN",
        value: "true",
        defaultValue: "true",
        updatedAt: "2026-12-26T10:00:00Z",
        updatedBy: "system"
      }
    ]);
  });

  it("renders immutable audit log entries", async () => {
    renderWithQuery(<AuditLogsPage />);
    expect(await screen.findByText("ROLE_CREATED")).toBeInTheDocument();
    expect(screen.getByText("AUDITOR")).toBeInTheDocument();
    expect(screen.getByText("admin")).toBeInTheDocument();
  });

  it("renders protected iam-react OAuth2 client safely", async () => {
    renderWithQuery(<ClientsAdminPage />);
    expect(await screen.findByText("IAM React Application")).toBeInTheDocument();
    expect(screen.getByText("Protected")).toBeInTheDocument();
    expect(screen.getByText("Required")).toBeInTheDocument();
  });

  it("renders categorized system settings", async () => {
    renderWithQuery(<SettingsPage />);
    expect(await screen.findByText("Self-service registration")).toBeInTheDocument();
    expect(screen.getByText("authentication")).toBeInTheDocument();
  });
});
