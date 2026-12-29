# Ashkan Ticketing — Frontend API Contract (Draft)

This is a proposed integration contract for the React client and Java 21 / Spring Boot 3 backend. It does not imply that these endpoints currently exist.

## Conventions
- Base path: `/api/v1`
- JSON: `application/json; charset=utf-8`
- Dates/timestamps: ISO-8601 UTC; Persian calendar formatting belongs in the UI.
- IDs are opaque server-generated strings; the client must not infer sequences.
- Authentication: `Authorization: Bearer <access-token>` (refresh strategy TBD).
- Authorization, tenant isolation, SLA enforcement, attachment validation and audit history are backend responsibilities.

## Ticket model
```json
{
  "id": "TKT-2026-001",
  "title": "Unable to access attendance system",
  "description": "Detailed description",
  "category": "TECHNICAL",
  "status": "NEW",
  "priority": "HIGH",
  "requester": { "id": "usr_123", "displayName": "Sample Customer" },
  "assignee": { "id": "usr_456", "displayName": "Support Agent" },
  "createdAt": "2026-12-27T18:30:00Z",
  "updatedAt": "2026-12-27T18:45:00Z",
  "dueAt": null,
  "messageCount": 2
}
```
Requester and assignee are distinct. Assignment must never change requester identity or remove the ticket from the customer's portal.

## Proposed endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/auth/login` | Authenticate |
| POST | `/auth/refresh` | Refresh credentials, if adopted |
| GET | `/auth/me` | Current user and permissions |
| GET | `/tickets` | Paginated/searchable list |
| POST | `/tickets` | Create ticket |
| GET | `/tickets/{ticketId}` | Ticket details |
| PATCH | `/tickets/{ticketId}` | Update permitted fields |
| PUT | `/tickets/{ticketId}/assignee` | Assign/unassign |
| GET | `/tickets/{ticketId}/messages` | Conversation history |
| POST | `/tickets/{ticketId}/messages` | Public reply/internal note |
| POST | `/tickets/{ticketId}/attachments` | Multipart upload |
| GET | `/users` | Permission-protected user directory |
| GET | `/reports/summary` | Dashboard aggregates |

## List query parameters
`page`, `size`, `sort`, `status`, `priority`, `category`, `requesterId`, `assigneeId`, `q`.

## Response envelope
```json
{
  "data": {},
  "meta": { "page": 0, "size": 20, "total": 1 },
  "error": null
}
```
Recommended HTTP semantics: 400 validation, 401 unauthenticated, 403 unauthorized, 404 missing resource, 409 conflicting update.

## Integration checklist
- Replace demo `sessionStorage` authentication with a real auth client.
- Add a centralized HTTP client, token handling, request cancellation and error mapping.
- Replace localStorage ticket mutations with API calls and server responses.
- Keep requester and assignee identities independent.
- Implement server-side pagination and filtering.
- Upload file bytes as multipart; selected-file metadata is not an upload.
- Add contract/integration tests against the implemented backend.

## Backend decisions still required
Role/permission matrix; SQLite migrations and production database strategy; session/refresh-token strategy; attachment limits/storage; SLA calendars, holidays and pause rules.


## Phase 9 authentication implementation
Authentication routes now implemented:
- `POST /api/v1/auth/register` — `{ "fullName": "...", "email": "...", "password": "..." }`
- `POST /api/v1/auth/login` — `{ "email": "...", "password": "..." }`
- `POST /api/v1/auth/refresh` — `{ "refreshToken": "..." }`
- `POST /api/v1/auth/logout` — `{ "refreshToken": "..." }`
- `GET /api/v1/auth/me` — requires `Authorization: Bearer <accessToken>`

Token response is wrapped in `{ "data": { "accessToken": "...", "refreshToken": "...", "tokenType": "Bearer", "expiresIn": 900, "user": { "id": "...", "fullName": "...", "email": "...", "role": "CUSTOMER" } }, "meta": null, "error": null }`.
Public registration is customer-only; privileged roles must be provisioned through a trusted administrative process.

## Ticket management (Phase 10)
All ticket endpoints require `Authorization: Bearer <accessToken>`.

- `POST /api/v1/tickets` — create a ticket. Body: `{ "title": "...", "description": "...", "category": "TECHNICAL", "priority": "MEDIUM", "dueAt": null }`. The authenticated user is always the requester; clients cannot choose requester, status, or assignee.
- `GET /api/v1/tickets` — paginated list. Query parameters: `status`, `priority`, `category`, `q`, `page` (zero-based), `size` (1–100), `sort` (`createdAt`, `updatedAt`, `priority`, `status`, `title`). Customers only see their own tickets; agents and admins see all.
- `GET /api/v1/tickets/{id}` — ticket details, subject to ownership/staff access.
- `PATCH /api/v1/tickets/{id}` — update ticket content. Staff may also change `priority`, `status`, and `dueAt`; customers may edit content only while status is `NEW` or `OPEN`.
- `PUT /api/v1/tickets/{id}/assignee` — staff-only assignment. Body: `{ "assigneeId": "user-uuid" }`; target must have role `AGENT` or `ADMIN`.

Enums: `TicketStatus` = `NEW`, `OPEN`, `IN_PROGRESS`, `WAITING_FOR_CUSTOMER`, `RESOLVED`, `CLOSED`; `TicketPriority` = `LOW`, `MEDIUM`, `HIGH`, `URGENT`; `TicketCategory` = `TECHNICAL`, `BILLING`, `ACCOUNT`, `GENERAL`.

List response uses the standard envelope; `meta.page`, `meta.size`, and `meta.total` describe pagination. Sorting is descending and restricted to the documented allow-list.

## Phase 11 — Ticket conversations, attachments and activity history
All routes below require a valid Bearer access token and enforce ticket-level access. Customers can access only their own ticket conversations and files; agents/admins can access ticket conversations for support operations.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/tickets/{ticketId}/messages` | Read chronological public conversation |
| POST | `/api/v1/tickets/{ticketId}/messages` | Add a public message; JSON `{ "body": "..." }` |
| GET | `/api/v1/tickets/{ticketId}/attachments` | List attachment metadata |
| POST | `/api/v1/tickets/{ticketId}/attachments` | Upload one multipart field named `file` |
| GET | `/api/v1/tickets/{ticketId}/attachments/{attachmentId}/download` | Download an authorized attachment |
| GET | `/api/v1/tickets/{ticketId}/activities` | Read chronological activity history |

Messages are limited to 10,000 characters. Uploads are limited to 10 MiB and accepted extensions/content types are JPG/JPEG, PNG, WEBP, PDF, TXT, DOCX and XLSX. Files are stored outside the public web root under `./data/uploads` by default; configure `ASHKAN_UPLOAD_DIR` to change the location. The upload directory is excluded from Git.

Activity events currently include `MESSAGE_ADDED` and `ATTACHMENT_ADDED`. Messages are public customer/agent replies; private internal notes are intentionally not exposed by this API yet. Antivirus scanning, content-signature inspection, cloud object storage, retention policies and notification delivery remain future hardening tasks.


## Notifications (Phase 12)

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/notifications?page=0&size=20` | Current user's notifications (paginated) |
| GET | `/api/v1/notifications/unread-count` | Current user's unread count |
| PATCH | `/api/v1/notifications/{id}/read` | Mark one notification as read |
| POST | `/api/v1/notifications/read-all` | Mark all current user's notifications as read |

WebSocket STOMP endpoint: `/ws`; user destination: `/user/queue/notifications`.

## Reports and dashboard (Phase 13)
All report endpoints require a Bearer access token. Dates are ISO-8601 instants (UTC recommended). The maximum requested range is 366 days.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/reports/dashboard?from=2026-01-01T00:00:00Z&to=2026-01-31T23:59:59Z` | Dashboard metrics, status/priority breakdown, daily counts and staff performance |
| GET | `/api/v1/reports/tickets.csv?from=...&to=...` | Excel-compatible UTF-8 CSV export |

ADMIN and AGENT users receive team-wide metrics. CUSTOMER users receive metrics and CSV rows for their own tickets only; agent performance is omitted. `averageResolutionHours` is currently an approximation from ticket creation to its latest update for tickets currently RESOLVED/CLOSED, not an immutable resolution timestamp. `averageFirstResponseHours` measures the first staff message for tickets created in the selected range. Daily buckets use UTC. CSV values are quoted and escaped; Excel can open the UTF-8 export.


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

## Workflow automation (Phase 18)

All rule-management endpoints require `ADMIN`:
- `GET /api/v1/workflow/rules`
- `POST /api/v1/workflow/rules`
- `PUT /api/v1/workflow/rules/{id}`
- `DELETE /api/v1/workflow/rules/{id}`

Rule payload fields: `category` (`TECHNICAL`, `BILLING`, `ACCOUNT`, `GENERAL`), `teamId`, optional `priorityOverride` (`LOW`, `MEDIUM`, `HIGH`, `URGENT`), and `enabled`.

`GET /api/v1/workflow/tickets/{ticketId}/history` returns the latest workflow execution records and requires `ADMIN` or `AGENT`.
