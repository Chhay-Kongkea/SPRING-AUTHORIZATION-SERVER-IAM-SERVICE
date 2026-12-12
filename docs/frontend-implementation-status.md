# IAM frontend implementation status

## Part 2 — User account self-service

Implemented in this phase:

- Profile retrieval and update through `GET/PATCH /api/me`.
- Profile response fields for username, email, name, phone number, picture URL, locale, status, roles, and timestamps.
- Password change through `PUT /api/me/password`.
- Account activity persistence and self-service read API.
- Account deactivation request persistence, status API, and duplicate pending-request protection.
- React profile, account activity, and deactivation screens using TanStack Query, React Hook Form, Tailwind, and shadcn-style components.

## Part 2 API contracts

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/me` | Authenticated user's profile |
| PATCH | `/api/me` | Authenticated user's profile update |
| PUT | `/api/me/password` | Current-password-verified password change |
| GET | `/api/me/activity?limit=50&offset=0&eventType=` | Authenticated user's activity |
| GET | `/api/me/deactivation` | Latest deactivation request status |
| POST | `/api/me/deactivation` | Create a deactivation request |

Self-service ownership is always derived from the authenticated JWT subject. No user ID is accepted from the browser for these endpoints.

## Verification

- Backend `compileJava`: passed.
- Backend `test`: passed.
- Frontend TypeScript check: passed.
- Frontend Vitest: passed (1 existing test).
- Frontend production build: passed.

Known limitation: profile picture is currently represented by the existing `pictureUrl` profile field. Multipart file storage/upload is not yet implemented because the backend has no configured file-storage contract.
