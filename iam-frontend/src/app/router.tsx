import { lazy, Suspense } from "react";

const ExistingApp = lazy(() => import("../App"));

function RouterLoading() {
  return <div className="app-loading" role="status">Loading…</div>;
}

/**
 * Route integration point. Existing routes remain available while future
 * feature routes are migrated into src/features one module at a time.
 */
export function AppRouter() {
  return <Suspense fallback={<RouterLoading />}><ExistingApp /></Suspense>;
}
