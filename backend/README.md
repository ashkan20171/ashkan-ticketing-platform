# Ashkan Ticketing — Backend

Backend foundation for Ashkan Ticketing, using Java 21, Spring Boot 3, SQLite and a layered package structure.

## Requirements
- JDK 21
- Gradle 8.14+ (or generate/use the Gradle wrapper from a local Gradle installation)

## Run
```bash
gradle bootRun
```
Health check:
`GET http://localhost:8080/api/v1/health`

Run tests:
```bash
gradle test
```

## Current scope
- Spring Boot application and configuration
- SQLite + Spring Data JPA
- User entity and ADMIN / AGENT / CUSTOMER roles
- BCrypt password encoder
- Stateless security baseline, CORS for local Vite development
- Standard API response and validation error format
- Public health endpoint and context test

## Important security note
All endpoints except the health check currently require authentication, but the JWT/login flow is not implemented yet. Do not expose this service publicly or treat it as production-ready. No default administrator or demo password is seeded.

## Phase 11 — Conversations and attachments
- Chronological public ticket messages with sender identity and timestamps.
- Multipart file upload with a 10 MiB limit and allow-listed file types/extensions.
- Private filesystem storage outside the public web root; configure `ASHKAN_UPLOAD_DIR`.
- Authenticated attachment listing and download with ticket-level authorization.
- Activity history for message and attachment events.
- Customers can access only conversations and files belonging to their own tickets.

### Conversation endpoints
- `GET/POST /api/v1/tickets/{ticketId}/messages`
- `GET/POST /api/v1/tickets/{ticketId}/attachments`
- `GET /api/v1/tickets/{ticketId}/attachments/{attachmentId}/download`
- `GET /api/v1/tickets/{ticketId}/activities`

See `docs/API-CONTRACT.md` for request/response details.

## Remaining hardening
- Flyway migrations (SQLite-compatible) instead of schema auto-update.
- Automated integration tests for conversation and attachment access.
- File signature inspection, antivirus scanning, storage retention and cloud object storage.
- Private internal notes, notification delivery and unread counters.

## Configuration
- `ASHKAN_JWT_SECRET`: strong secret of at least 32 UTF-8 bytes.
- `ASHKAN_UPLOAD_DIR`: private attachment storage directory (default `./data/uploads`).
- Upload size is capped at 10 MiB by Spring multipart configuration.


## Phase 9 — Authentication and authorization
- Public customer registration, login, refresh-token rotation and logout endpoints.
- Signed JWT access tokens (15-minute default) and opaque refresh tokens (14-day default).
- Refresh tokens are stored as SHA-256 hashes and revoked on rotation/logout.
- BCrypt password hashing and stateless bearer-token security filter.
- Public registration cannot set a role; it always creates CUSTOMER.
- `/api/v1/auth/me` returns the authenticated account.
- `/api/v1/users` is protected for ADMIN and AGENT roles.

### Authentication endpoints
- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `GET /api/v1/auth/me` (Bearer token required)

### Required configuration
Set `ASHKAN_JWT_SECRET` to a cryptographically random value of at least 32 UTF-8 bytes before deployment. The fallback in `application.yml` is for local development only and must be replaced.

### Security limitations
- Refresh token is returned in the JSON response; the frontend should keep it in a secure, HttpOnly cookie in production. A backend cookie-based flow is a future hardening task.
- Password reset, email verification, brute-force throttling, account lockout, and administrator provisioning are not implemented yet.
- `logout` revokes the refresh token. A previously issued access token remains valid until its short expiry.
- Do not expose the development fallback secret or SQLite database in production.

## Phase 10 — Ticket management
The backend now includes ticket creation, details, editing, staff assignment, filtering, search, and pagination. Ticket requester identity is derived from the authenticated account (never from request JSON). Customers can only access their own tickets and cannot change workflow status or priority; agents/admins can manage and assign tickets. See `docs/API-CONTRACT.md` for endpoint contracts and enum values.


## Phase 12 – Notifications & read tracking

- Per-user persistent notifications with unread counts and read timestamps.
- Notification list pagination, mark-one-read, and mark-all-read endpoints.
- STOMP WebSocket endpoint at `/ws`; authenticated clients subscribe to `/user/queue/notifications`.
- A new ticket message notifies the other conversation participant; unassigned tickets notify up to 50 agents/admins.

### Notification API

- `GET /api/v1/notifications?page=0&size=20`
- `GET /api/v1/notifications/unread-count`
- `PATCH /api/v1/notifications/{id}/read`
- `POST /api/v1/notifications/read-all`

WebSocket clients connect to `/ws` using the same authenticated HTTP session/handshake context and subscribe to `/user/queue/notifications`. The server sends only to the authenticated user's principal destination. The current simple broker is in-memory; persisted notifications remain available after reconnect.

## Phase 13 — Dashboard and reporting
- Date-range dashboard metrics with ticket totals, active tickets, overdue tickets, status and priority breakdowns, and daily ticket volume.
- Staff performance summary (assigned and resolved counts) for ADMIN/AGENT accounts.
- Average first staff response time and an explicitly approximate resolution-duration metric.
- UTF-8 CSV export with quoting/escaping; compatible with Excel.
- Customers are restricted to their own ticket data; staff receive team-wide reports.
- Endpoints: `GET /api/v1/reports/dashboard?from=<ISO_INSTANT>&to=<ISO_INSTANT>` and `GET /api/v1/reports/tickets.csv?from=<ISO_INSTANT>&to=<ISO_INSTANT>`.
- Report windows are limited to 366 days. Date grouping uses UTC.


## Phase 16 — User, Team & Access Management

All administration endpoints below require an authenticated ADMIN token. Agent lookup remains available to ADMIN/AGENT at `GET /api/v1/users/agents`.

- `GET /api/v1/users` — list users (ADMIN)
- `GET /api/v1/users/agents` — enabled staff accounts (ADMIN/AGENT)
- `POST /api/v1/users` — create account with initial password and role (ADMIN)
- `PATCH /api/v1/users/{id}` — update display name, role and enabled state (ADMIN)
- `GET /api/v1/users/permissions` — role-to-permission matrix (ADMIN)
- `GET /api/v1/users/{id}/audit` — latest role/account status audit entries (ADMIN)
- `GET /api/v1/teams` — list support teams (ADMIN)
- `POST /api/v1/teams` — create team (ADMIN)
- `PATCH /api/v1/teams/{id}` — update team (ADMIN)
- `PUT /api/v1/teams/{id}/members/{userId}` — add enabled staff member (ADMIN)
- `DELETE /api/v1/teams/{id}/members/{userId}` — remove member (ADMIN)
- `DELETE /api/v1/teams/{id}` — delete team (ADMIN)

Public registration still creates CUSTOMER accounts only. User creation through the administration API accepts ADMIN, AGENT or CUSTOMER roles. Passwords must be 10–72 characters. Role permissions are currently a server-defined matrix; custom per-user permission overrides and ticket-to-team assignment are future work.
