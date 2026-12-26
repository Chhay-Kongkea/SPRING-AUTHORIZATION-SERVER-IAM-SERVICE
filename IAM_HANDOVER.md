# IAM Project Handover

## Architecture

- Backend: Spring Boot multi-module project under `iam-service` with domain core, application service, persistence, infrastructure, REST API, web, and main modules.
- Frontend: React + TypeScript + Vite under `iam-frontend`.
- Internal Gradle dependencies retain the Maven-style coordinates and are resolved through the existing composite/dependency-substitution configuration in `iam-service/build.gradle`.
- Vite production output is served by Spring Boot from `iam-service/iam-main/src/main/resources/static`; development uses Vite HMR.
- PostgreSQL is managed with Liquibase. The master changelog is `iam-service/iam-main/src/main/resources/db/changelog/db.changelog-master.yaml`; Hibernate schema validation remains enabled.

## Completed Work

The project history includes:
- Initial architecture/API audit, React OIDC Authorization Code + PKCE integration, React UI migration while preserving JTE, Gradle dependency-resolution correction, authentication/runtime corrections.
- Phase 4 account management and Phase 4.1 secure session management.
- Phase 5.1 admin overview and user search/status/pagination.
- **Phase 5 (this pass)**: completed all remaining Management requirements (A–J) across backend, Liquibase migration `009`, security hardening, audit logging, React admin UI, and unit/component tests:
  - Fixed `AdminOverviewRepositoryAdapter` raw SQL bug (`deleted` → `is_deleted`).
  - **A. User Role Assignment**: privilege escalation guards (`AssignRolesToUserUseCase`, `RevokeRoleFromUserUseCase`), self-revoke protection for `ADMIN`, active roles included in `GET /api/users` list & `GET /api/users/{uuid}` detail, React Users → Roles tab.
  - **B. User Permission Assignment**: `UserAuthoritiesResult` now distinguishes `roleDerivedPermissions`, `directPermissions` (`GRANT`/`DENY`), and effective `permissions`; privilege escalation guards; React Users → Permissions tab.
  - **C. Role Management**: safe deletion check preventing deletion of system roles or roles assigned to active users (`ConflictDomainException`), search/active filters, `GET /api/roles/{uuid}/user-count`, `GET /api/roles/{uuid}/permissions`, consistent `RoleResponse` DTOs, `UpdateRoleUseCase` preserves permissions, full React `RolesAdminPage`.
  - **D. Permission Management**: duplicate permission code now returns HTTP 409 (`ConflictDomainException`), safe deletion check preventing deletion of system permissions or permissions with active role/user assignments, search/active filters, `GET /api/permissions/{uuid}/assignment-count`, consistent `PermissionResponse` DTOs, full React `PermissionsAdminPage`.
  - **E. User Sessions**: admin session listing with status (`ACTIVE`/`REVOKED`/`EXPIRED`), single revocation, and revoke-all; never exposes raw tokens, cookies, or `authorization_id`; React Users → Sessions tab with explicit `JSESSIONID` limitation notice.
  - **F. User Login History**: paginated & filterable real persisted `login_history` query (`successful`, `search`, `from`, `to`); React Users → Login History tab.
  - **G. OAuth2/OIDC Client Management**: hexagonal `OAuthClientRepository` + `JdbcOAuthClientRepository` + `OAuthClientController` (`/api/clients`, `ROLE_ADMIN`), safe CRUD, one-time secret rotation (`POST /api/clients/{clientId}/rotate-secret`), enable/disable via `iam_oauth2_client_metadata`, never exposes stored client secret hashes, protects `iam-react` (Authorization Code + PKCE) and `iam-dcr-bootstrap`, full React `ClientsAdminPage`.
  - **H. Account Security Management**: `GET /api/admin/users/{userUuid}/security` (status, lock/expiry flags, failed login attempts, last login, password changed timestamp, active session count, linked providers, deactivation request — no secrets); self-disable/self-lock protection; admin password reset revokes all active OAuth2 sessions; React Users → Account Security tab.
  - **I. Audit Logs**: immutable `audit_logs` table, `AuditLogService` with automatic redaction of sensitive metadata keys (`password`, `secret`, `token`, `cookie`, `authorization`, `credential`, `privatekey`, `jwk`), read-only `GET /api/admin/audit-logs` (`ROLE_ADMIN`, no update/delete endpoints), wired across user/role/permission/session/client/settings/registration events, React `AuditLogsPage`.
  - **J. System Configuration**: `system_settings` table with 7 meaningful, non-secret, strictly validated settings (`app.organization_name`, `app.support_email`, `auth.registration_enabled`, `auth.default_locale`, `security.max_failed_login_attempts`, `security.password_min_length`, `session.idle_timeout_minutes`); `auth.registration_enabled` is enforced in `AuthController.register`; `GET/PUT /api/admin/settings` (`ROLE_ADMIN`, audited), React `SettingsPage`.
  - Fixed React routing in `App.tsx` so all authenticated views render inside `Layout` and all `/admin/**` routes enforce `RequireAuthority`.

## Security Architecture

- Spring Authorization Server is the OAuth2/OIDC authority and uses the `iam-react` public client with Authorization Code + PKCE (S256).
- JWTs carry a `sid` claim. Bearer API requests are checked by `RevokedSessionFilter` against `iam_security_session`.
- Refresh-token revocation removes the corresponding OAuth2 authorization/session record through the existing revocation port.
- Spring Security and CSRF protection remain active; API CSRF behavior follows the existing `ApiSecurityConfiguration`.
- Stateful web and authorization-server chains explicitly use Spring Security's `XorCsrfTokenRequestAttributeHandler` with the existing `CookieCsrfTokenRepository`. The React authorization login submits the URL-safe masked `_csrf` form parameter returned by `/csrf`; it does not submit the raw `XSRF-TOKEN` cookie. `/csrf` is a token bootstrap endpoint, not a CSRF bypass.
- Every `/api/admin/**` and `/api/clients/**` management endpoint requires `ROLE_ADMIN`; `/api/users/**`, `/api/roles/**`, `/api/permissions/**` retain fine-grained authority checks plus server-side privilege-escalation prevention.
- Deactivated accounts are rejected by the existing account-status/security checks.
- Limitation: `/api/me/sessions` and `/api/admin/users/{uuid}/sessions` track OAuth2 Bearer-token sessions in `iam_security_session` and do not independently enumerate browser `JSESSIONID` servlet sessions.

## Implemented APIs

### Account APIs
- `GET/PATCH /api/me`
- `PUT /api/me/password`
- `GET /api/me/identities`, `DELETE /api/me/identities/{identityUuid}`
- `GET /api/me/sessions`, `DELETE /api/me/sessions/{sessionId}`, `POST /api/me/sessions/revoke-others`, `POST /api/me/sessions/current/revoke`
- `GET /api/me/login-history`, `GET /api/me/activity`
- `GET/POST /api/me/deactivation`

### Management APIs
- `GET /api/admin/overview` (`ROLE_ADMIN`)
- `GET /api/users` (optional `search`, `enabled`, includes active `roles`), `POST /api/users`, `GET /api/users/{uuid}`, `PATCH /api/users/{uuid}`, `DELETE /api/users/{uuid}`
- `GET /api/users/{uuid}/authorities` (includes `roles`, `roleDerivedPermissions`, `directPermissions`, effective `permissions`)
- `POST /api/users/{uuid}/enable|disable|lock|unlock`, `PUT /api/users/{uuid}/password` (revokes active sessions), `POST /api/users/{uuid}/roles`, `DELETE /api/users/{uuid}/roles/{roleUuid}`, `POST /api/users/{uuid}/permissions`, `DELETE /api/users/{uuid}/permissions/{permissionUuid}`, `GET/DELETE /api/users/{uuid}/identities`
- `GET /api/roles` (optional `search`, `active`), `POST /api/roles`, `GET /api/roles/{uuid}`, `GET /api/roles/{uuid}/user-count`, `GET /api/roles/{uuid}/permissions`, `PATCH /api/roles/{uuid}`, `POST /api/roles/{uuid}/activate|deactivate`, `DELETE /api/roles/{uuid}`, `POST /api/roles/{uuid}/permissions`, `DELETE /api/roles/{uuid}/permissions/{permissionUuid}`
- `GET /api/permissions` (optional `search`, `active`), `POST /api/permissions`, `GET /api/permissions/{uuid}`, `GET /api/permissions/{uuid}/assignment-count`, `PATCH /api/permissions/{uuid}`, `POST /api/permissions/{uuid}/activate|deactivate`, `DELETE /api/permissions/{uuid}`
- `GET /api/admin/users/{userUuid}/sessions` (optional `status`), `DELETE /api/admin/users/{userUuid}/sessions/{sessionId}`, `DELETE /api/admin/users/{userUuid}/sessions` (`ROLE_ADMIN`)
- `GET /api/admin/users/{userUuid}/login-history` (paginated; optional `successful`, `search`, `from`, `to`) (`ROLE_ADMIN`)
- `GET /api/admin/users/{userUuid}/security` (`ROLE_ADMIN`)
- `GET /api/clients` (optional `search`, `enabled`), `GET /api/clients/{clientId}`, `POST /api/clients`, `PUT /api/clients/{clientId}`, `POST /api/clients/{clientId}/rotate-secret`, `POST /api/clients/{clientId}/enable|disable`, `DELETE /api/clients/{clientId}` (`ROLE_ADMIN`)
- `GET /api/admin/audit-logs` (read-only, paginated; optional `action`, `targetType`, `targetId`, `actor`, `outcome`, `search`, `from`, `to`) (`ROLE_ADMIN`)
- `GET /api/admin/settings`, `GET /api/admin/settings/{key}`, `PUT /api/admin/settings/{key}` (`ROLE_ADMIN`)

## Database Changes

- `006-account-history-and-deactivation.sql` — account login/deactivation persistence.
- `007-account-activity-uuid-compatibility.sql` — account-activity UUID compatibility repair.
- `008-security-sessions.sql` — persistent security-session/revocation metadata and indexes.
- `009-audit-logs-and-system-settings.sql` — immutable `audit_logs` table + indexes, `system_settings` table + 7 seeded non-secret defaults, and `iam_oauth2_client_metadata` table preserving Spring Authorization Server's `oauth2_registered_client` schema.

## Verification

- Backend `:iam-service:iam-main:compileJava`: passed.
- Backend `:iam-service:iam-main:test`, `:iam-service:iam-main:build`, `:iam-service:iam-domain:iam-domain-core:test`, `:iam-service:iam-infrastructure:test`: passed (`BUILD SUCCESSFUL`).
  - `Phase5ManagementTest`: 10 tests, 0 failures, 0 errors.
  - `RevokedSessionFilterTest`: 1 test, 0 failures, 0 errors.
  - `SecuritySessionUseCaseTest`: 2 tests, 0 failures, 0 errors.
  - Integration tests (`IamPostgresIntegrationTest`, `IamRestApiIntegrationTest`, `IamSecurityIntegrationTest`) remain skipped unless `-Diam.integration=true`.
- Note: Mockito inline mock-maker requires running Gradle tests outside the Windows sandbox because the sandbox blocks the JVM attach named pipe.
- Frontend `npm run lint` (`tsc --noEmit`): passed.
- Frontend `npm test -- --run`: passed (2 test files, 4 tests: `pages.test.tsx` + `adminPages.test.tsx`).
- Frontend `npm run build` (`tsc -b && vite build`): passed (output written to `iam-service/iam-main/src/main/resources/static`; only existing zod comment / chunk-size warnings).
- CSRF-specific backend coverage: `CsrfTokenControllerTest` passed 4 tests covering masked-token issuance/cookie initialization plus valid, altered, and missing request tokens. The exact handler is explicit in `WebSecurityConfiguration` and `AuthorizationServerConfiguration`; `ApiSecurityConfiguration` continues its existing `/api/**` CSRF ignore because those endpoints are stateless Bearer-token APIs.
- CSRF-specific frontend coverage: `csrf.test.tsx` passed and verifies the hidden `_csrf` form field is populated with the `/csrf` response token and is included in submitted `FormData`.
- Live verification against rebuilt `iam-main` on port 9001 with PostgreSQL/Liquibase healthy: `GET /csrf` returned 200 and set `XSRF-TOKEN`; a real `POST /login` using the masked token and configured admin credentials returned 302 to `/`; altered and missing tokens both returned 403. This verifies both CSRF acceptance and credential login in the running service.
- **Post-login redirect investigation/fix:** the `reason=session-expired` redirect was generated by `iam-frontend/src/app/providers.tsx` after `iam-frontend/src/lib/axios.ts` received a 401 for `/api/me`. The API chain is intentionally stateless and requires a Bearer token; the successful Spring form login `JSESSIONID` is not itself an `/api/**` credential. The React OIDC user was stored by `oidc-client-ts` under `oidc.user:${authority}:${clientId}`, while `iam-frontend/src/lib/constants.ts` incorrectly read `user:${authority}:${clientId}`. Consequently the Axios interceptor sent no `Authorization` header after Authorization Code + PKCE, `/api/me` returned 401, and the generic 401 event redirected to `login?reason=session-expired`.
- Exact fix: changed `OIDC_STORAGE_KEY` to the `oidc-client-ts` key format and guarded the 401 session-expired event with `hasStoredOidcAccessToken()`. This keeps the existing Bearer API security and avoids treating a server-only form-login session as an expired OIDC session. Modified files for this fix: `iam-frontend/src/lib/constants.ts`, `iam-frontend/src/lib/axios.ts`; targeted coverage is in `iam-frontend/src/lib/axios.test.ts`.
- Runtime browser verification against the rebuilt app on port 9000: Authorization Code + PKCE completed; the browser stored the OIDC user under `oidc.user:http://localhost:9000:iam-react`; Axios `/api/me` request included `Authorization: Bearer` and returned 200; `/api/admin/overview` was requested with the Bearer token; the dashboard rendered with the admin navigation. The explicit `/csrf` + form-login check still returned 200 then 302 and issued the normal successful-login redirect. No token, cookie, or password values were recorded.
- Runtime limitation: a separate non-admin account was not created solely for this verification pass, so a live non-admin browser/API denial was not claimed. Existing server-side `ROLE_ADMIN` route protection and backend tests remain in place.
- `git diff --check`: passed (0 whitespace errors; CRLF notices only).
- Final backend `:iam-service:test`: passed (`BUILD SUCCESSFUL`, 34 actionable tasks; no failures).
- Final frontend `npm run lint`: passed; `npm test -- --run`: passed (4 test files, 9 tests); `npm run build`: passed (only existing Zod comment and chunk-size warnings).

## Remaining Limitations

- Browser `JSESSIONID` servlet sessions cannot be independently enumerated via the OAuth2 session management APIs.
- OAuth2 client `enabled` flag is tracked in `iam_oauth2_client_metadata` without altering Spring Authorization Server's `RegisteredClientRepository` bean graph.
- `security.max_failed_login_attempts`, `security.password_min_length`, and `session.idle_timeout_minutes` are persisted, validated, and audited policy settings; `auth.registration_enabled` is actively enforced in `AuthController.register`, while the remaining numeric policy values are not yet dynamically wired into Hibernate/Spring Boot servlet timeout or static regex validators.
- Authenticated live-database / browser end-to-end verification should be run against a running PostgreSQL instance after starting `iam-main`.

## Git State

- Branch: `assignment_07`
- HEAD: `cfd2ac3`
- Working tree: contains all Phase 5 modifications and new files (uncommitted). Nothing was discarded or reset.
