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
