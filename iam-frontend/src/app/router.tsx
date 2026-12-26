import { lazy, Suspense } from "react";

const ExistingApp = lazy(() => import("../App"));

function RouterLoading() {
  return <div className="app-loading" role="status">Loading…</div>;
}

export function AppRouter() {
  return <Suspense fallback={<RouterLoading />}><ExistingApp /></Suspense>;
}
