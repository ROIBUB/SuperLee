# Development progress

Working plan for the full-stack modernization. Updated at the end of every phase.

| Phase | Content | Status |
| --- | --- | --- |
| 1 | Independent project, PostgreSQL, Flyway, seven business bug fixes, 51 tests | Done |
| 2 | Spring Boot, dependency injection, HikariCP, Spring transactions, profiles | In progress |
| 3 | Driving licences as an attribute, delivery planning by date and shift | Planned |
| 4 | REST API, OpenAPI, Postman collection | Planned |
| 5 | Spring Security, BCrypt, JWT, role based access, demo accounts | Planned |
| 6 | Frontend infrastructure | Planned |
| 7 | Design system (Forest & Sand) | Planned |
| 8 | Application screens | Planned |
| 9 | Full integration | Planned |
| 10 | Backend, frontend and end-to-end tests | Planned |
| 11 | Docker Compose, CI, README | Planned |
| 12 | Demo reset, publication review, final report | Planned |

## Technical decisions

- **Spring Boot 4.1 on Java 17.** The source layout (`dev`, `tests`) and the academic layers
  (`DataLayer`, `DomainLayer`, `ServiceLayer`, `PresentationLayer`) are kept. The API is a new layer, `ApiLayer`.
- **One HikariCP pool.** The academic JDBC classes get a transaction-aware view of it, so they join Spring transactions.
- **Branch schema per request.** Stock of branch N lives in schema `branch_N`. `BranchContext` selects it for the
  current thread and `BranchDataSource` applies it to every connection.
- **No in-memory copies of deliveries, trucks or categories.** The database is the only source of truth.
- **The CLI still works** and runs in the same application with the `cli` profile.
