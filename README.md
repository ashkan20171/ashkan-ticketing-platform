# Ashkan Ticketing — Phase 14 (Full-stack integration)

This release combines the React/Vite client and the Java 21 / Spring Boot 3 backend.

## Project layout

- `frontend/` — React 18 + Vite client (Persian RTL UI)
- `backend/` — Spring Boot REST API + SQLite

## Requirements

- Node.js 20+ and npm
- Java 21
- Gradle 8+ (or generate the Gradle wrapper using `backend/scripts/bootstrap-gradle-wrapper.ps1` on a machine with Gradle installed)

## 1. Configure backend

In PowerShell:

```powershell
cd backend
Copy-Item .env.example .env
```

Set a strong JWT key (at least 32 bytes) in the process environment and optionally configure the initial administrator:

```powershell
$env:ASHKAN_JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes-long"
$env:ASHKAN_BOOTSTRAP_ADMIN_NAME = "Ashkan Administrator"
$env:ASHKAN_BOOTSTRAP_ADMIN_EMAIL = "admin@example.com"
$env:ASHKAN_BOOTSTRAP_ADMIN_PASSWORD = "replace-with-a-long-random-password"
gradle bootRun
```

The bootstrap administrator is created only when both email and password are provided and the email does not already exist. Public registration always creates a `CUSTOMER` account; it cannot assign privileged roles.

SQLite database: `backend/data/ashkan-ticketing.db` (created at runtime). Uploaded files default to `backend/data/uploads`.

## 2. Configure and run frontend

Open a second PowerShell window:

```powershell
cd frontend
npm install
Copy-Item .env.example .env
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` and `/ws` to the backend at `http://localhost:8080`.

## Integrated flows

- Login and registration call `/api/v1/auth/*`; access and rotating refresh tokens are stored by the client.
- The client validates the current user through `/api/v1/auth/me` on reload.
- Ticket list, creation, status changes, assignment, messages, attachments, and downloads use backend endpoints.
- Dashboard report summary calls `/api/v1/reports/dashboard` for the trailing 30-day window.
- Ticket enums are translated between stable backend values and Persian UI labels in `frontend/src/api/mappers.js`.

## Important limitations in this phase

- Access/refresh tokens are held in browser `localStorage`; a production deployment should move refresh credentials to Secure, HttpOnly, SameSite cookies and add a suitable CSRF strategy.
- The UI does not yet subscribe to the WebSocket notification destination. The backend notification APIs and broker remain available for the next integration phase.
- Internal notes are not exposed because the current conversation API only supports public messages.
- User administration, notification center, and some legacy dashboard widgets still contain UI-only/demo behavior and are not represented as fully integrated in this phase.
- The backend currently uses Hibernate `ddl-auto: update`; production should adopt versioned database migrations and a hardened deployment profile.

## Validation performed

Frontend Node test suite: 12 tests passed. A Vite production build was not run because npm dependency installation did not complete in the build environment. Backend Gradle compilation and tests were not run because Gradle is unavailable in the build environment.


## Phase 15 – Real-time notifications
See `PHASE15-NOTES.md` for WebSocket JWT authentication, React live notification subscription, unread badge, and notification read tracking.


## Phase 16
This archive includes Phase 16 user administration, role-based permission matrix, support teams, staff membership, and audit logs. See `PHASE16-NOTES.md` and the backend API contract for endpoint details.

## Phase 17 – SLA automation

- SLA policies are stored per ticket priority (`/api/v1/sla/policies`). The first request (or scheduled scanner) seeds defaults if no policies exist.
- Admins can update response/resolution targets and warning lead time in minutes.
- `GET /api/v1/sla/status` returns current first-response and resolution states for active tickets (ADMIN/AGENT).
- A scheduled scanner runs every `app.sla.scan-interval-ms` (default 60 seconds) and emits one warning and one breach event per metric/ticket, with persisted idempotency keys and notifications to requester and assignee.
- Override scan cadence with `APP_SLA_SCAN_INTERVAL_MS` only if configured through Spring relaxed binding; the canonical property is `app.sla.scan-interval-ms`.
- SLA deadlines in this phase are calculated from ticket creation time and the current priority policy. Business-hours calendars, pause-on-customer-wait, historical policy snapshots, and distributed scheduler locking remain future hardening items.


## Phase 19
See `PHASE19-NOTES.md` for business calendar, SLA calculations and escalation APIs.


## Phase 20
See `PHASE20-NOTES.md` for ticket audit history, persisted holidays and pause-aware SLA calculations.


## Phase 21
See `PHASE21-NOTES.md` for security auditing, session management and API rate limiting.


## Phase 22 — Deployment

See `PHASE22-NOTES.md`, `docker-compose.yml`, and `.env.example` for container deployment, health checks, CI, and SQLite backup procedures.


## Phase 23 — Secure authentication

See `PHASE23-SECURE-AUTH.md` for HttpOnly refresh-cookie flow, Origin allow-list, session revocation and deployment settings.


## Phase 24 — Account security

See `PHASE24-ACCOUNT-SECURITY.md` for session management, security history, password change/recovery, and SMTP configuration.


## Phase 25 — Account security UI

React now includes account sessions, session revocation, security-event history, password change, and forgot/reset password screens. See `PHASE25-UI.md` for behavior and setup.

## Phase 26 – Admin Security Dashboard

Phase 26 adds an administrator-only security monitoring area with 24-hour authentication metrics, temporarily locked accounts, manual account unlock, failed-login IP threshold signals, and recent security-event CSV export. See `PHASE26-SECURITY-DASHBOARD.md` for endpoint details and operational limitations.

### Phase 27 — RBAC and user governance

Role-based permission authorities are loaded during authentication, sensitive user-management endpoints enforce specific permissions, and administrators can inspect per-user audit history from the UI. Self-demotion/deactivation is blocked to reduce accidental administrative lockout.


## Phase 28 — Workflow Automation Observability

Admin users can inspect paginated workflow execution history and export the current page as CSV. See [PHASE28-WORKFLOW-AUTOMATION.md](PHASE28-WORKFLOW-AUTOMATION.md).


## Phase 29 — Scheduled SLA Monitoring

Administrators can pause or resume scheduled SLA scans. See [PHASE29-SLA-AUTOMATION.md](PHASE29-SLA-AUTOMATION.md).

## Phase 30 — Reporting & Analytics

The reporting workspace now supports date-range filtering, server-backed KPIs, daily ticket volume, status and priority breakdowns, agent performance summaries, and authenticated CSV export. See `PHASE30-REPORTING-ANALYTICS.md` for metric definitions and verification limitations.

### Phase 31 — Professional reporting exports
See [`PHASE31-REPORT-EXPORTS.md`](PHASE31-REPORT-EXPORTS.md) for XLSX/PDF export endpoints, filters, and access-control notes.


## Phase 32 — Scheduled Reports
Admin users can create daily, weekly, or monthly report schedules, pause or delete them, and download archived CSV snapshots. Configure SMTP before enabling email delivery. See `PHASE32-SCHEDULED-REPORTS.md`.

## Phase 33 — Report delivery observability
- Admin-only delivery attempt history and aggregate success/failure counters.
- Persistent audit of scheduled report email delivery attempts, including duration and bounded error details.
- See `PHASE33-OPERATIONS-MONITORING.md` for API and operational notes.
"# ashkan-ticketing-platform" 
