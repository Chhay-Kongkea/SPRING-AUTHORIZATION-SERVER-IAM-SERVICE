import type { HttpHandler } from "msw";

// Feature-specific handlers belong next to the feature that owns the contract.
export const handlers: HttpHandler[] = [];
