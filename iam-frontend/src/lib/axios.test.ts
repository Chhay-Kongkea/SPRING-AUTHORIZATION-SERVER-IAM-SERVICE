// @vitest-environment jsdom

import { afterEach, describe, expect, it } from "vitest";
import { OIDC_STORAGE_KEY } from "./constants";
import { hasStoredOidcAccessToken } from "./axios";

describe("OIDC session detection", () => {
  afterEach(() => sessionStorage.clear());

  it("does not treat a server-only form-login session as an expired OIDC session", () => {
    expect(hasStoredOidcAccessToken()).toBe(false);
  });

  it("recognizes a stored OIDC access-token session", () => {
    sessionStorage.setItem(OIDC_STORAGE_KEY, JSON.stringify({ access_token: "present" }));
    expect(hasStoredOidcAccessToken()).toBe(true);
  });

  it("rejects malformed or tokenless OIDC storage", () => {
    sessionStorage.setItem(OIDC_STORAGE_KEY, "not-json");
    expect(hasStoredOidcAccessToken()).toBe(false);
    sessionStorage.setItem(OIDC_STORAGE_KEY, JSON.stringify({}));
    expect(hasStoredOidcAccessToken()).toBe(false);
  });
});
