# JTE-to-React migration inventory

## Normal IAM pages

| JTE template | Routes | Responsibility | Migration target |
|---|---|---|---|
| `login.jte` | `/login` | Local credentials, social login links, Telegram login, localized messages | React `/login`; REST credential token endpoint; OAuth links remain server entry points |
| `register.jte` | `/register` | Registration form and validation | React `/register` and `POST /api/auth/register` |
| `index.jte` | `/` | Account dashboard, claims, roles, permissions, navigation, logout | React `/dashboard` and protected layout |
| `profile-edit.jte` | `/profile/edit` | Personal profile update | React `/profile` and `PATCH /api/me` |
| `change-password.jte` | `/profile/password` | Password change | React `/security` and `PUT /api/me/password` |
| `linked-accounts.jte` | `/profile/accounts` | Identity listing, linking, unlinking | React `/linked-accounts` and identity APIs/OAuth callbacks |
| `connected-apps.jte` | `/profile/apps` | Connected OAuth client listing and revocation | React `/connected-apps`; API already exposes the revocation domain but needs REST coverage |
| `telegram-email-completion.jte` | `/auth/telegram/email` | Finish Telegram linking with email | React Telegram completion route or callback-compatible API |
| `telegram-verification-sent.jte` | `/auth/telegram/verification-sent` | Verification status page | React status route |

## Required server-rendered page

| JTE template | Routes | Why it remains |
|---|---|---|
| `consent.jte` | `/oauth2/consent` | Spring Authorization Server posts the approval decision back to `/oauth2/authorize`; it is an authorization-server interaction, not a normal IAM application page |

Partials used only by the pages above (`languageSwitcher.jte`, `telegramWidget.jte`) are migrated with their parent pages or removed with the parent templates.

## Existing REST coverage

The repository already has REST controllers for registration, self-service profile/password/identities/sessions/login history/activity/deactivation, users, roles, permissions, assignments, and token login. The current React app has only partial route and API coverage: dashboard, profile, security, linked accounts, users, roles, and permissions are present, while connected applications, account-session/history detail, admin session/history/audit, client administration, and system configuration are not complete.

## Migration completion rule

Normal application navigation must resolve to the React SPA. JTE must not render `/`, `/login`, `/register`, profile pages, account pages, Telegram status pages, or admin pages. Only `/oauth2/consent` remains JTE-backed.
