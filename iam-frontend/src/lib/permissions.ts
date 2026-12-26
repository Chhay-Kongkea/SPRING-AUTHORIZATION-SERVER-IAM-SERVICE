import type { User } from "oidc-client-ts";

type AccessTokenClaims = { authorities?: unknown };

function decodeClaims(token: string): AccessTokenClaims {
  try {
    const payload = token.split(".")[1];
    if (!payload) return {};
    const normalized = payload.replace(/-/g, "+").replace(/_/g, "/");
    const decoded = atob(normalized.padEnd(normalized.length + ((4 - normalized.length % 4) % 4), "="));
    return JSON.parse(decoded) as AccessTokenClaims;
  } catch {
    return {};
  }
}

export function getAuthorities(user: User | null | undefined): string[] {
  const claim = user ? decodeClaims(user.access_token).authorities : undefined;
  return Array.isArray(claim) ? claim.filter((value): value is string => typeof value === "string") : [];
}

export function hasAnyAuthority(user: User | null | undefined, required: string[]): boolean {
  const authorities = getAuthorities(user);
  return required.some((authority) => authorities.includes(authority));
}
