# Part 2 API contract mapping

## Existing contracts reused

- `GET /api/me` — authenticated profile read; ownership comes from JWT subject.
- `PATCH /api/me` — validated profile update; supports given/family name, locale, phone number, picture URL, and existing OIDC profile fields.
- `PUT /api/me/password` — validated password change with current-password verification and confirmation matching.

## Contracts added

### Account activity

`GET /api/me/activity?limit=50&offset=0&eventType=PROFILE_UPDATED`

Returns an array of:

```json
{
  "id": "uuid",
  "eventType": "PROFILE_UPDATED",
  "description": "Profile information was updated",
  "occurredAt": "2026-12-10T10:00:00Z"
}
```

Supported event types currently recorded by the self-service API are `PROFILE_UPDATED`, `PASSWORD_CHANGED`, and `DEACTIVATION_REQUESTED`.

### Account deactivation

`GET /api/me/deactivation` returns the latest request or `null`.

`POST /api/me/deactivation`

Request:

```json
{ "reason": "Optional explanation, maximum 500 characters" }
```

Response status: `201 Created`.

Response:

```json
{
  "id": "uuid",
  "status": "REQUESTED",
  "reason": "Optional explanation",
  "requestedAt": "2026-12-10T10:00:00Z"
}
```

Only one request with `REQUESTED` status can be pending for a user. The endpoint does not delete or disable the account.
