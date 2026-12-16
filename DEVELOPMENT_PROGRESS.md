# Development progress

Working plan for the full-stack modernization. Updated at the end of every phase.

| Phase | Content | Status |
| --- | --- | --- |
| 1 | Independent project, PostgreSQL, Flyway, seven business bug fixes, 51 tests | Done |
| 2 | Spring Boot, dependency injection, HikariCP, Spring transactions, profiles | Done |
| 3 | Driving licences as an attribute, delivery planning by date and shift | Done |
| 4 | REST API, OpenAPI, Postman collection | Code done; mapping table, Postman and API tests open |
| 5 | Spring Security, BCrypt, JWT, role based access, demo accounts | Code done; security tests and production admin open |
| 6 | Frontend infrastructure | Planned |
| 7 | Design system (Forest & Sand) | Planned |
| 8 | Application screens | Planned |
| 9 | Full integration | Planned |
| 10 | Backend, frontend and end-to-end tests | Planned |
| 11 | Docker Compose, CI, README | Planned |
| 12 | Demo reset, publication review, final report | Demo data and reset job written, reset not tested; rest open |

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

Verified: 77 tests pass. A smoke run of the packaged application on an empty temporary PostgreSQL loaded the demo data,
all 7 demo accounts logged in, every GET endpoint answered the administrator, other roles got 403 where expected,
and anonymous or wrong-password requests got 401.

Not yet verified: the write endpoints through HTTP, token refresh, logout, password change, the demo reset,
the `cli` profile after the API was added.

## Next steps

1. API mapping table, REST/authentication/authorization tests, demo reset test.
2. Bootstrap administrator for an empty production database, `prod` profile settings, Postman collection.
3. Phases 6-9: frontend.
4. Phases 10-12: tests, Docker Compose, CI, README, publication review, final report.
