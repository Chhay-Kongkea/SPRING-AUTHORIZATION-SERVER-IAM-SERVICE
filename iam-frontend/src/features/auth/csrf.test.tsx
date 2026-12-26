// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ConsentPage, LoginPage } from "./AuthPages";

vi.mock("react-oidc-context", () => ({
  useAuth: () => ({
    isLoading: false,
    activeNavigator: undefined,
    signinRedirect: vi.fn()
  })
}));

vi.mock("react-i18next", () => ({
  useTranslation: () => ({
    t: (key: string) => key,
    i18n: { language: "en" }
  })
}));

describe("CSRF initialization for auth forms", () => {
  beforeEach(() => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          token: "masked-csrf-token-value",
          parameterName: "_csrf",
          headerName: "X-XSRF-TOKEN"
        })
      })
    );
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("loads masked CSRF token from /csrf before enabling authorization login form", async () => {
    const { container } = render(
      <MemoryRouter initialEntries={["/login?authorize=true"]}>
        <LoginPage />
      </MemoryRouter>
    );

    const hidden = await waitFor(() => {
      const input = container.querySelector('input[type="hidden"][name="_csrf"]') as HTMLInputElement | null;
      expect(input).not.toBeNull();
      return input!;
    });

    expect(hidden.value).toBe("masked-csrf-token-value");
    expect(new FormData(hidden.form!).get("_csrf")).toBe("masked-csrf-token-value");
    expect(screen.getByRole("button", { name: "signIn" })).toBeEnabled();
    expect(fetch).toHaveBeenCalledWith(
      "/csrf",
      expect.objectContaining({ method: "GET", credentials: "same-origin", cache: "no-store" })
    );
  });

  it("loads masked CSRF token for OAuth2 consent page", async () => {
    render(
      <MemoryRouter initialEntries={["/oauth2/consent?client_id=iam-react&scope=openid+profile&state=abc"]}>
        <ConsentPage />
      </MemoryRouter>
    );

    const allow = await screen.findByRole("button", { name: "Allow" });
    await waitFor(() => expect(allow).toBeEnabled());
  });
});
