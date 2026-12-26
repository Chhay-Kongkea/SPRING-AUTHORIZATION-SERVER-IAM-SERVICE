# IAM Project Handover

## Architecture

- Backend: Spring Boot multi-module project under `iam-service` with domain core, application service, persistence, infrastructure, REST API, web, and main modules.
- Frontend: React + TypeScript + Vite under `iam-frontend`.
- Internal Gradle dependencies retain the Maven-style coordinates and are resolved through the existing composite/dependency-substitution configuration in `iam-service/build.gradle`.
- Vite production output is served by Spring Boot from `iam-main/src/main/resources/static`; development uses Vite HMR.
- PostgreSQL is managed with Liquibase. The master changelog is `iam-service/iam-main/src/main/resources/db/changelog/db.changelog-master.yaml`; Hibernate schema validation remains enabled.

## Completed Work

The project history includes the initial architecture/API audit, React OIDC Authorization Code + PKCE integration, React UI migration while preserving JTE, Gradle dependency-resolution correction, authentication/runtime corrections, Phase 4 account management, Phase 4.1 secure session management, and the Phase 5.1 admin overview/user-management implementation.

## Security Architecture

- Spring Authorization Server is the OAuth2/OIDC authority and uses the `iam-react` public client with Authorization Code + PKCE (S256).
- JWTs carry a `sid` claim. Bearer API requests are checked by `RevokedSessionFilter` against `iam_security_session`.
- Refresh-token revocation removes the corresponding OAuth2 authorization/session record through the existing revocation port.
- Spring Security and CSRF protection remain active; API CSRF behavior follows the existing `ApiSecurityConfiguration`.
- Deactivated accounts are rejected by the existing account-status/security checks.
- Limitation: `/api/me/sessions` tracks OAuth2 bearer-token sessions and does not independently enumerate browser `JSESSIONID` sessions.

## Implemented APIs

### Account APIs

- `GET/PATCH /api/me` — view/update the authenticated profile.
- `PUT /api/me/password` — change the authenticated user password.
- `GET /api/me/identities`, `DELETE /api/me/identities/{identityUuid}` — supported external identities.
- `GET /api/me/sessions`, `DELETE /api/me/sessions/{sessionId}`, `POST /api/me/sessions/revoke-others`, `POST /api/me/sessions/current/revoke` — security-session listing and revocation. Browser-session limitation remains.
- `GET /api/me/login-history` and `GET /api/me/activity` — persisted login/activity data.
- `GET/POST /api/me/deactivation` — deactivation status/request.

### Management APIs

- `GET /api/admin/overview` — newly implemented real database-backed administrator statistics and recent activity; protected by the existing ADMIN authorization rule.
- `/api/users` and `/api/users/{uuid}` — existing user CRUD/detail APIs. Listing now supports optional `search` and `enabled` filters while preserving the existing endpoint and response contract.
- Existing user status, password, role, and permission assignment operations remain in the user controller/use-case architecture.
- Role, permission, OAuth2 client, and other administrative pages/APIs exist in the current tree, but their complete runtime/assignment verification is outside Phase 5.1.

## Database Changes

- `006-account-history-and-deactivation.sql` — account login/deactivation persistence.
- `007-account-activity-uuid-compatibility.sql` — account-activity UUID compatibility repair.
- `008-security-sessions.sql` — persistent security-session/revocation metadata and indexes.
- Phase 5.1 added no database migration.

## Verification

- Backend `:iam-main:compileJava`: passed.
- Backend `test`: passed.
- Backend `build`: passed.
- Frontend `npm run lint`: passed.
- Frontend `npm test -- --run`: passed (1 test file, 1 test).
- Frontend `npm run build`: passed; Vite emitted only existing bundle-size/comment warnings.
- `git diff --check`: passed (existing CRLF warnings were reported by Git, with no whitespace errors).
- Earlier runtime verification confirmed PostgreSQL/Liquibase startup, Hibernate validation, `/login` availability, and unauthenticated `/api/me` returning 401. A separate authenticated runtime query of the new admin overview endpoint was not performed in this phase.

## Remaining Assignment Scope

The next management scope includes: User Role Assignment, User Permission Assignment, Role Management, Permission Management, User Sessions, User Login History, OAuth2/OIDC Client Management, Account Security Management, Audit Logs, and System Configuration. Several have existing code/pages, but require targeted completeness and runtime verification.

Partially verified account items include external-account linking (limited to supported provider identities), browser `JSESSIONID` session visibility, and full browser end-to-end OAuth/token/session lifecycle testing.

## Git State

- Branch: `assignment_07`
- HEAD: `812cb7c`
- Working tree: contains the pre-existing Phase 4/4.1 changes plus the Phase 5.1 changes; no changes were discarded or reset.
- Phase 5.1 additions include `AdminOverviewResult`, `AdminOverviewRepository`, `GetAdminOverviewUseCase`, `AdminOverviewRepositoryAdapter`, `AdminOverviewController`, `AdminOverviewResponse`, and the user search/status extensions in the user repository/use-case/controller stack, plus the corresponding React dashboard and users-page integration.

## Recommended Next Phase

After review, begin Phase 5.2 with this prompt:

> Inspect the current IAM source and complete the remaining Management requirements only: verify and implement missing User Role Assignment, User Permission Assignment, Role Management, Permission Management, User Sessions, User Login History, OAuth2/OIDC Client Management, Account Security Management, Audit Logs, and System Configuration. Reuse existing APIs/use cases and preserve security, Gradle architecture, JTE, React OIDC/PKCE, and all current working-tree changes. Add only genuinely missing functionality, tests, and React integrations; report unsupported requirements instead of inventing behavior. Run backend/frontend verification and stop after Phase 5.2.

