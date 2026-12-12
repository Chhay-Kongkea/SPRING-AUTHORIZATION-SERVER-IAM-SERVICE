# Homework 2 API coverage

| Requirement | Existing API | Status | Gap |
|---|---|---|---|
| Profile view/update | `GET/PATCH /api/me` | Partial | Picture upload/storage is not implemented. |
| Change password | `PUT /api/me/password` | Implemented | Password reset flow is not exposed. |
| Linked accounts | `GET/DELETE /api/me/identities/{identityUuid}` | Partial | Link endpoints are provider-specific and not exposed as a general REST flow. |
| Active sessions | `GET /api/me/sessions` | Implemented | Sessions are persisted with device, IP, creation, and activity metadata. |
| Session termination/all devices | `DELETE /api/me/sessions/{sessionId}`, `POST /api/me/sessions/revoke-others`, `POST /api/me/sessions/current/revoke` | Implemented | Revocation is ownership-scoped and enforced for access tokens carrying a session ID. |
| Login history | `GET /api/me/login-history` | Implemented | Successful and known-user failed attempts are persisted with timestamp and device metadata. |
| Account activity | None | Missing | Requires audit/activity event persistence and API. |
| Account deactivation | None | Missing | Requires a self-service deactivation use case/API. |
| Admin overview/statistics | None | Missing | Requires aggregate query API. |
| User CRUD/status | `/api/users`, `/api/users/{uuid}`, status operation endpoints | Implemented | Frontend can use existing contracts. |
| User role assignment | `/api/users/{uuid}/roles` | Implemented | Frontend can use existing contracts. |
| User permission assignment | `/api/users/{uuid}/permissions` | Implemented | Frontend can use existing contracts. |
| Admin user sessions/history | None | Missing | Same session and history services as account features. |
| Role management | `/api/roles` and role operation endpoints | Implemented | Frontend can use existing contracts. |
| Permission management | `/api/permissions` and operation endpoints | Implemented | Frontend can use existing contracts. |
| OAuth client CRUD | `POST/GET /connect/register` only | Partial | GET/update/delete/list administration APIs are missing. |
| Account security management | User lock/unlock/reset password endpoints | Partial | Audit/history and policy management are missing. |
| Audit logs | None | Missing | Requires audited event store and filter API. |
| System configuration | None | Missing | Requires persisted configuration model and secured API. |

This checklist deliberately distinguishes real backend behavior from UI-only placeholders. The React application only calls implemented APIs; missing requirements remain explicit backend work.
