# Development progress

Working plan for the full-stack modernization. Updated at the end of every phase.

| Phase | Content | Status |
| --- | --- | --- |
| 1 | Independent project, PostgreSQL, Flyway, seven business bug fixes, 51 tests | Done |
| 2 | Spring Boot, dependency injection, HikariCP, Spring transactions, profiles | Done |
| 3 | Driving licences as an attribute, delivery planning by date and shift | Done |
| 4 | REST API, OpenAPI, Postman collection | Done |
| 5 | Spring Security, BCrypt, JWT, role based access, demo accounts | Done |
| 6 | Frontend infrastructure | Planned |
| 7 | Design system (Forest & Sand) | Planned |
| 8 | Application screens | Planned |
| 9 | Full integration | Planned |
| 10 | Backend, frontend and end-to-end tests | Planned |
| 11 | Docker Compose, CI, README | Planned |
| 12 | Demo reset, publication review, final report | Demo data and reset done and tested; review and report open |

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

Verified: 96 tests pass, including authentication, authorization, the business flow over HTTP and the demo reset.
Smoke runs of the packaged application: demo profile (all 7 demo accounts, every GET endpoint), empty `prod`
installation (first administrator, demo login closed) and start of the `cli` menus.
API reference: `docs/API.md`, `docs/openapi.json`, Postman collection.

## Next steps

1. Phases 6-9: React frontend and integration.
2. Phase 10: frontend and end-to-end tests.
3. Phases 11-12: Docker Compose, CI, README, publication review, final report.
