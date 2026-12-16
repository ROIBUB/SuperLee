# Final implementation report

This report describes the modernization. Later work, current test results and open items are in
[PORTFOLIO_READINESS_REPORT.md](PORTFOLIO_READINESS_REPORT.md), which supersedes the figures below.

SuperLee – Retail Management System. Written on 2026-12-16.

## 1. Phases

| Phase | Result |
| --- | --- |
| 1 Independent project and stabilisation | PostgreSQL, Flyway, seven business bug fixes, 51 tests |
| 2 Spring Boot | Dependency injection, HikariCP, Spring transactions, profiles |
| 3 Planning model | Driving licences as an attribute, delivery planning by date and shift |
| 4 REST API | 92 operations on 75 paths, OpenAPI, Postman collection |
| 5 Security | BCrypt, JWT with refresh sessions, permissions, demo accounts, login limit |
| 6–7 Web client and design system | React client, "Forest & Sand" light and dark themes |
| 8–9 Screens and integration | All business screens on the real API; no mock data |
| 10 Tests | Backend, component and browser tests |
| 11 Infrastructure | Docker Compose with health checks, CI workflow, README |
| 12 Portfolio | Demo data and nightly reset, publication review, this report. Web client dependencies audited; Java dependencies not |

## 2. Architecture

```
Browser → nginx (static client, /api proxy) → ApiLayer → ServiceLayer → DomainLayer → DataLayer → PostgreSQL
                                                     Console client ↗
```

Reads go through query classes (`dev/DataLayer/query`). Writes go through `ServiceLayer/*Operations`,
which call the academic domain managers inside one transaction. Each branch has its own schema,
selected per request from the signed-in user.

## 3. Technologies used

Java 17, Spring Boot 4.1.3, Spring Security, springdoc, JDBC, HikariCP, Flyway, PostgreSQL 17,
React 19, TypeScript 6, Vite 8, Tailwind CSS 4, Radix UI (own components in the style of shadcn/ui),
Lucide, React Router, TanStack Query and Table, React Hook Form, Zod, Recharts, dnd-kit,
JUnit 5, Testcontainers, Vitest, Testing Library, Playwright, Docker Compose, nginx, GitHub Actions.
No ORM, microservices, Kafka or Redis.

## 4. Screens

Sign in with demo role picker · Dashboard · Employees, employee details, Roles and branches ·
Weekly schedule, My schedule · Products, product details, Categories, Shortages, Defective items,
Discounts, Sales · Suppliers, supplier details · Purchase orders, order details with receipt,
Periodic orders · Deliveries, delivery details, Delivery wizard, Trucks, Drivers · Settings ·
Notification centre.

## 5. API

Base path `/api/v1`: authentication, dashboard, notifications, employees, shifts, products,
inventory, orders, suppliers and deliveries. Full list: [docs/openapi.json](docs/openapi.json),
conventions and permissions: [docs/API.md](docs/API.md).

## 6. Database changes

Migrations `V1`–`V8`: schema, missing constraints, delivery request lifecycle, weekly driver and
truck assignments, delivery shift, driver licences, accounts (hashed passwords, sessions) and
operations (activity log, notification reads).

## 7. Test results

| Suite | Tests | Result |
| --- | --- | --- |
| Backend, unit and integration (`./mvnw test`) | 96 | all pass |
| Client components (`npm test`) | 21 | all pass |
| Browser (`npm run e2e`) on a fresh Docker Compose stack | 9 | all pass |
| TypeScript and lint | – | no errors |

The backend tests include authentication, authorization, rollback and concurrency (double booking,
double receipt). The 51 tests of phase 1 are part of the 96.

Defects found by these tests and fixed: a blank page after planning a delivery, and demo logins
rejected behind the reverse proxy (the port was lost in the forwarded headers).

## 8. Business flow

Verified in the browser against the real system: shortage → orders → delivery wizard (date, shift,
truck, driver) → the booked truck is shown as taken → dispatch → arrival → receipt with expiry
dates → stock has increased and stays increased after a reload → completion. A received order
offers no second receipt.

## 9. Screenshots

See [docs/screenshots](docs/screenshots).

## 10. Commits

The history starts at `923b233` (tag `academic-baseline`); `git log --oneline` lists every step.
The work of this modernization is on the branch `main`. Nothing was pushed.

## 11. Running it

```sh
cp .env.example .env      # set DB_PASSWORD
docker compose up --build --wait
# http://localhost:3000
```

Development and test commands: [README.md](README.md).

## 12. Demo users

**Explore Demo** signs in without a password as: Administrator (`admin`), Store Manager
(`maya.cohen`), HR Manager (`noa.levi`), Transport Manager (`amir.haddad`), Warehouse Manager
(`daniel.katz`), Store Keeper (`yael.mizrahi`), Cashier (`omer.shapiro`).
The form accepts `admin` / `admin`. All of this exists only with demo data.

## 13. Status of the functionality

**Implemented and tested** (automated tests): sign in, sign out, session restore, permissions,
hiring, moving shift assignments (menu, drag and drop, rollback on refusal), notifications,
the supply flow, stock isolation between branches, sales, demo reset, first administrator.

**Implemented, not covered by an automated browser test** (the screens load without errors and use
tested server logic where noted above): salary, contract, role and licence changes; dismissal;
product creation, price and minimum changes, defects, discounts; suppliers and agreements; periodic
orders; trucks and drivers; changing or cancelling a delivery; availability and reported hours;
password change. Drag and drop was not tried on a touch screen.

**Not implemented** (the academic system has no rule for it): editing or removing a supplier,
cancelling a purchase order, editing product details other than price and minimum, editing a branch,
exporting or printing reports, "forgot password", languages other than English.

## 14. Remaining limitations

- Notifications are not pushed; they refresh when the user acts or navigates.
- The login limit is in memory (one API instance).
- Date fields are native browser inputs.
- Accessibility was designed for but not audited; layouts were checked for overflow at 390, 768
  and 1366 pixels and reviewed by eye on a sample of screens.
- The console interface is only verified to start.
- Java dependencies have no vulnerability audit or licence list; web client development packages are not included in the audit.

## 15. Before GitHub or a live demo

1. Decide about the university e-mail address in the commit history.
2. Get the team's consent for `CREDITS.md` and choose a licence together.
3. Audit the Java dependencies and list their licences.
4. Push to a private repository and check the CI workflow; it has never run on GitHub.
5. Deploy following [docs/PUBLICATION_REVIEW.md](docs/PUBLICATION_REVIEW.md).

## CV achievements

Only the work after the `academic-baseline` tag; the original system was built by the whole team.

- Turned a console-based academic system for a supermarket chain into a full-stack web application
  with a Spring Boot REST API (92 operations) and a React and TypeScript client.
- Added role based security with BCrypt and JWT, and branch-isolated access to stock.
- Built an end-to-end supply flow (shortage, order, truck and driver booking, receipt) with
  transactional rules that reject double booking and double receipt under concurrency.
- Wrote 126 automated tests (96 backend, 21 component, 9 browser) and a Docker Compose setup with a
  CI workflow.
