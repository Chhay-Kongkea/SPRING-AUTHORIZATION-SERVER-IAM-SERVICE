// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { SecurityPage } from "./pages";

vi.mock("react-oidc-context", () => ({
  useAuth: () => ({
    removeUser: vi.fn()
  })
}));

vi.mock("./api", () => ({
  iamApi: {
    changePassword: vi.fn(),
    sessions: vi.fn(),
    loginHistory: vi.fn(),
    revokeSession: vi.fn(),
    revokeOtherSessions: vi.fn(),
    revokeCurrentSession: vi.fn()
  }
}));

import { iamApi } from "./api";

describe("SecurityPage", () => {
  beforeEach(() => {
    vi.mocked(iamApi.sessions).mockResolvedValue([
      {
        sessionId: "current-session",
        createdAt: "2026-12-09T10:00:00Z",
        lastActivityAt: "2026-12-09T10:05:00Z",
        expiresAt: "2026-12-10T10:05:00Z",
        ipAddress: "127.0.0.1",
        userAgent: "Test Browser",
        current: true
      }
    ]);
    vi.mocked(iamApi.loginHistory).mockResolvedValue([
      {
        successful: false,
        occurredAt: "2026-12-09T09:00:00Z",
        ipAddress: "127.0.0.1",
        userAgent: "Test Browser",
        failureReason: "Bad credentials"
      }
    ]);
  });

  it("renders active sessions and login history from the API", async () => {
    const queryClient = new QueryClient({
      defaultOptions: {
        queries: {
          retry: false
        }
      }
    });

    render(
      <QueryClientProvider client={queryClient}>
        <SecurityPage />
      </QueryClientProvider>
    );

    expect(await screen.findByText("This device")).toBeInTheDocument();
    expect(await screen.findByText("Failed sign-in")).toBeInTheDocument();
    expect(screen.getByText("Bad credentials")).toBeInTheDocument();
  });
});
