# Development progress

Working plan for the full-stack modernization. Updated at the end of every phase.

| Phase | Content | Status |
| --- | --- | --- |
| 1 | Independent project, PostgreSQL, Flyway, seven business bug fixes, 51 tests | Done |
| 2 | Spring Boot, dependency injection, HikariCP, Spring transactions, profiles | Done |
| 3 | Driving licences as an attribute, delivery planning by date and shift | Done |
| 4 | REST API, OpenAPI, Postman collection | Done |
| 5 | Spring Security, BCrypt, JWT, role based access, demo accounts | Done |
| 6 | Frontend infrastructure | Done |
| 7 | Design system (Forest & Sand) | Done |
| 8 | Application screens | Done |
| 9 | Full integration | Done |
| 10 | Backend, frontend and end-to-end tests | Done |
| 11 | Docker Compose, CI, README | Done; CI not yet run on GitHub |
| 12 | Demo reset, publication review, final report | Reset, review and report done; web client dependencies audited, Java audit open |

## Technical decisions

- **Spring Boot 4.1 on Java 17.** The source layout (`dev`, `tests`) and the academic layers
  (`DataLayer`, `DomainLayer`, `ServiceLayer`, `PresentationLayer`) are kept. The API is a new layer, `ApiLayer`.
- **One HikariCP pool.** The academic JDBC classes get a transaction-aware view of it, so they join Spring transactions.
- **Branch schema per request.** Stock of branch N lives in schema `branch_N`. `BranchContext` selects it for the
  current thread and `BranchDataSource` applies it to every connection.
- **No in-memory copies of deliveries, trucks or categories.** The database is the only source of truth.
- **The CLI still works** and runs in the same application with the `cli` profile.
- **The API** (`ApiLayer`) reads through query classes (`DataLayer/query`) and writes through the services
  (`ServiceLayer/*Operations`), which call the domain managers in one transaction.
- **Security.** Short-lived JWT in memory, session token in an HttpOnly cookie (only its hash is stored), roles are read
  from the database on every request, stock is limited to the user's own branch.
- **Demo.** `demo_data.sql` is the test baseline. With `DEMO_SHOWCASE` it gets realistic names and history
  (`demo_showcase.sql`, `demo_names.csv`). The reset job exists only in the profile `demo` and only for a database
  that has the demo marker.

## Status on 2026-12-16

Verified: 96 backend tests, 21 component tests and 9 browser tests pass; type check and lint are clean;
`docker compose up` starts healthy and keeps its data across a restart.
Details and what is not covered: `FINAL_IMPLEMENTATION_REPORT.md`.

## Next steps

1. Audit the Java dependencies and their licences.
2. Decisions for the owner before publishing: `docs/PUBLICATION_REVIEW.md`.

# Portfolio readiness (started 2026-12-16)

Not allowed without the owner: push, remote repository, deployment, purchases, history rewrite, deleting local
data or volumes, changing the academic project, publishing team members' details, choosing a licence.
Compose checks use their own project name and ports (`-p superlee-verify`), never the default project.
Interview and resume documents are private and live outside the repository (`../SuperLee-private/`, Hebrew for interviews).

## Round 1 - UI/UX and product
- [x] 11 Business checks first: availability conflicts, cross-branch scheduling, dashboard branch scope, order ids per branch
- [x] 2 Design system: light default, dark contrast, consistent sizes, short transitions, reduced motion, hover/focus/disabled, styled accessible date picker
- [x] 3 Sidebar (thin scrollbar, collapsible groups saved, active group open, initials avatar, no clipping) and header (branch, user; sticky without covering)
- [x] 4 Login: keep design, responsive and accessibility polish only
- [x] 5 Dashboard: greeting with display name, date, branch and data scope; action icons and hierarchy; KPI icons/semantic colours; date range for charts, clear dates, table view; pending action icons, urgency, branch
- [x] 6 Employees: initials, role colours, summary cards (active, per branch, contracts ending with adjustable threshold), openable rows, better detail page
- [x] 7 Schedule: aligned morning/evening, day/evening look, staffing progress and missing, availability warnings, compact view, drag feedback, touch, keyboard, rollback
- [x] 8 Products: summary cards, stock level bar against minimum, emphasis, openable rows
- [x] 9 Delivery wizard: stepper with circles and line, order table with search/filter and fixed summary, expandable dates, capacity use, licence match, reasons, keep choices, mobile
- [x] 10 Tables everywhere relevant: search, sort, filter, pagination, clear filters, result count, states, responsive

## Round 2 - reliability, security, QA
- [x] 12 TLS terminating proxy: forwarded headers, trusted proxies only, narrow CORS, per-client login limit, integration tests, local HTTPS check
- [x] 13 JWT secret, BCrypt, session expiry and logout, permissions, demo accounts cannot break access, demo/prod separation, Swagger exposure
- [x] 14 Demo data consistent and current, reset checked in isolation, shared environment notice
- [x] 15 Tests: backend, component and browser lists of the request
- [x] 16 Visual QA with screenshots at 390/768/1366/1920, both themes, keyboard, names, contrast
- [x] 17 Java and npm audits with no known vulnerabilities, licences, author e-mails, gitleaks on history (clean) and files (only the ignored .env)
- [x] 18 README steps verified in isolation, compose, health, migrations new and upgrade, persistence, PowerShell, `.env` without Docker

## Round 3 - portfolio and publication
- [x] 19 Repository tidy  - [x] 20 README (18 sections, Mermaid)  - [x] 21 14 screenshots
- [x] 22 docs/GITHUB_PUBLICATION_GUIDE.md  - [x] 23 docs/DEPLOYMENT_GUIDE.md and config files
- [x] 24 private INTERVIEW_PREPARATION.md (Hebrew)  - [x] 25 private resume bullets (5 targets x 3)
- [x] 28 PORTFOLIO_READINESS_REPORT.md and Hebrew summary (13 items)

## GitHub and Azure preparation (2026-12-16)
- [x] Azure layout (Container Apps with nginx and API, PostgreSQL over verified TLS), rehearsed locally
- [x] Demo restore after sleeping, pool settings applied, manual deploy workflow, Bicep, guide
- [x] Backup of the Git history outside the project; upload plan kept privately
- [ ] Owner: author e-mail decision, private repository and push, Azure portal steps, first deployment
