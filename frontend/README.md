# Ashkan Ticketing — React Frontend

React 18 + Vite frontend for Ashkan Ticketing. This phase connects authentication, ticket operations, conversations, file attachments, and reporting to the Spring Boot API.

## Run

```powershell
npm install
Copy-Item .env.example .env
npm run dev
```

Vite runs on `http://localhost:5173` and proxies `/api` and `/ws` to `http://localhost:8080`.

Set `VITE_API_BASE_URL` to override the default `/api/v1` API base.

## Tests

```powershell
npm test
```

## Phase 18 – Workflow rules
Administrators can open **گردش کار هوشمند** from the navigation to configure category-to-team assignment rules. A new ticket matching an enabled rule is assigned to the active support-team member with the lowest number of non-terminal assigned tickets. Rule changes are managed through `/api/v1/workflow/rules`.
