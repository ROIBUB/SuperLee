# SuperLee – Retail Management System

[![Live Demo](https://img.shields.io/badge/Live_Demo-open-2ea44f?style=for-the-badge)](https://superlee.purplepebble-79d3636f.belgiumcentral.azurecontainerapps.io)

[![Build](https://github.com/ROIBUB/SuperLee/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/ROIBUB/SuperLee/actions/workflows/build.yml)

The demo sleeps when nobody uses it, so the first visit can take up to a minute.

## 1. Project name and overview

SuperLee runs the back office of a supermarket chain: staff and weekly shifts, stock, suppliers,
purchase orders and truck deliveries, connected into one flow from a shortage on the shelf to the
goods arriving back.

It started as an academic team project with a console interface and was continued independently
into a full-stack web application. See [Academic origins and credits](#16-academic-origins-and-credits).

## 2. Product preview

![Dashboard](docs/screenshots/03-dashboard-light.png)

| Weekly schedule | Delivery planning |
| --- | --- |
| ![Schedule](docs/screenshots/07-weekly-schedule.png) | ![Delivery wizard](docs/screenshots/11-delivery-wizard.png) |

| Sign in | Dark theme | Phone |
| --- | --- | --- |
| ![Login](docs/screenshots/01-login.png) | ![Dark dashboard](docs/screenshots/04-dashboard-dark.png) | <img src="docs/screenshots/14-mobile-dashboard.png" alt="Phone" width="220"> |

More screens: [docs/screenshots](docs/screenshots). All people, companies and numbers in them are fictitious.

## 3. Key features

- **Dashboard** with live figures, stock received and sold over a chosen period, pending actions and recent activity.
- **Employees:** hiring, dismissal, roles, salaries, contracts, driving licences and contracts that end soon.
- **Shifts:** weekly schedule with drag and drop (and a menu and keyboard alternative), staffing
  progress per shift, warnings for assignments the employee did not offer, publication.
- **Inventory:** products, store and warehouse stock, shortages, defective items, discounts and sales.
- **Suppliers and orders:** catalogs, quantity discounts, shortage orders, periodic orders, goods receipt.
- **Logistics:** a five step delivery wizard that checks supply days, truck load, licences and double
  booking; dispatch, arrival per branch, completion.
- Permission based access, notifications, light and dark themes, phone to desktop layouts, a demo mode.

## 4. Technology stack

| Layer | Technology |
| --- | --- |
| Web client | React 19, TypeScript (strict), Vite, Tailwind CSS 4, Radix UI, TanStack Query and Table, React Hook Form, Zod, Recharts, dnd-kit |
| API | Java 17, Spring Boot 4.1, Spring Security (JWT, BCrypt), Bean Validation, springdoc OpenAPI |
| Data | PostgreSQL 17, plain JDBC (no ORM), HikariCP, Flyway |
| Tests | JUnit 5, Testcontainers, MockMvc, Vitest, Testing Library, Playwright |
| Operations | Docker Compose, nginx, GitHub Actions |

## 5. System architecture

```mermaid
flowchart LR
  B[Browser<br/>React client] --> N[nginx<br/>static files, reverse proxy]
  N -- /api --> A[ApiLayer<br/>REST, security, validation]
  A --> S[ServiceLayer<br/>transactions]
  S --> D[DomainLayer<br/>business rules]
  D --> J[DataLayer<br/>JDBC]
  A -- read models --> J
  J --> P[(PostgreSQL)]
  C[Console client] --> S
```

The layers of the academic system are kept. The REST API is a new layer on top of them, and the
console interface still starts with the `cli` profile.

## 6. Database architecture

Flyway migrations in `src/main/resources/db/migration` build the database.

| Schema | Content |
| --- | --- |
| `employees` | Branches, employees, roles, licences, weekly shifts and availability |
| `deliveries` | Trucks, delivery requests, deliveries, weekly driver and truck assignments |
| `branch_<n>` | Stock, products, suppliers, orders and sales of one branch |
| `operations` | Activity log, notifications, demo marker |

Each branch has its own stock schema. One connection pool serves all of them: a request sets the
`search_path` to the schema of the signed in user's branch, and without a branch no stock table is visible.

## 7. Core business workflow

```mermaid
flowchart LR
  S[Product below minimum] --> O[Order from the cheapest suppliers]
  O --> P[Plan delivery:<br/>orders, date, truck, driver]
  P --> T[Dispatch] --> R[Arrival per branch] --> G[Goods receipt<br/>with expiry dates]
  G --> I[Stock updated]
  R --> C[Delivery completed:<br/>truck and driver released]
```

## 8. Engineering challenges and solutions

| Challenge | Solution |
| --- | --- |
| A console program with global state had to serve concurrent web requests | Injected beans, one pooled `DataSource`, and a transaction aware proxy so the existing JDBC code joins Spring transactions |
| Separate stock per branch without a connection pool per branch | The connection's `search_path` is set from the user's branch; no request parameter can change it |
| Two users receive the same order, or book the same truck | A conditional status update for receipt, `SELECT ... FOR UPDATE` row locks, and database constraints |
| Order numbers repeat between branches | Orders are identified by branch and number through the API, the database and the delivery screens |
| Login limits and origin checks behind a TLS terminating proxy | Forwarded headers are accepted only from a configured proxy address; checked over HTTPS and by integration tests |
| A shared public demo | Fictitious data, demo accounts that visitors cannot break, and a reset that refuses to run on a database the demo did not create |

## 9. Authentication and authorization

- Passwords are stored as BCrypt hashes. Five failed attempts block a user name for that client address for a few minutes.
- A short lived JWT access token is kept in memory. The session token is an `HttpOnly`, `Secure`,
  `SameSite=Strict` cookie, and only its hash is stored. Signing out ends the session.
- Endpoints check permissions derived from the user's roles; the client hides what the server would refuse.

| Role | Can manage |
| --- | --- |
| HR manager | Employees, roles, weekly schedules |
| Transport manager | Deliveries, trucks, drivers |
| Store manager | Products, stock, sales, suppliers, orders |
| Warehouse manager | Shortages, suppliers, orders, goods receipt |
| Store keeper | Stock movements, goods receipt |
| Cashier | Sales |

## 10. Automated testing

| Suite | Tests | Covers |
| --- | --- | --- |
| Backend (`./mvnw verify`, needs Docker) | 106 | Business rules, API security, concurrency, demo reset, reverse proxy |
| Components (`cd frontend && npm test`) | 26 | Forms, tables, date picker, delivery wizard, scheduler, login |
| Browser (`cd frontend && npm run e2e`) | 14 | The supply flow, shifts with drag and drop, roles, session expiry, network errors |

The browser tests change data, so run them against a fresh demo installation:

```sh
cd frontend
npm ci
npx playwright install chromium        # once
E2E_BASE_URL=http://localhost:3000 npm run e2e
```

In PowerShell: `$env:E2E_BASE_URL = "http://localhost:3000"; npm run e2e`.

## 11. Local installation

Requirements: JDK 17, Node 24, Docker.

```sh
cp .env.example .env                              # PowerShell: Copy-Item .env.example .env
# edit .env and set DB_PASSWORD
docker compose up -d --wait db
./mvnw package -DskipTests                        # PowerShell: .\mvnw.cmd package -DskipTests
java -jar target/superlee-2.0.0.jar               # API on port 8081, settings from .env
```

In a second terminal:

```sh
cd frontend
npm ci
npm run dev                                       # client on http://localhost:5173
```

For the console interface add `--spring.profiles.active=cli`.

## 12. Docker setup

```sh
cp .env.example .env                              # set DB_PASSWORD
docker compose up --build --wait
```

Open <http://localhost:3000>. The web client and the database listen on `127.0.0.1` only.
`docker compose down` keeps the data, `docker compose down -v` deletes it.

To try the application behind HTTPS on your computer:

```sh
docker compose -f compose.yaml -f deploy/local-https/compose.tls.yaml up --build --wait
```

Then open <https://localhost:8443> (the browser warns about the local certificate).
For Azure or a server see [docs/DEPLOYMENT_GUIDE.md](docs/DEPLOYMENT_GUIDE.md).

## 13. Demo accounts

With the default `demo` profile choose **Explore Demo** and pick a role; no password is needed.

| User | Role |
| --- | --- |
| `admin` (password `admin` for the sign in form) | Administrator of all modules |
| `maya.cohen` | Store manager |
| `noa.levi` | HR manager |
| `amir.haddad` | Transport manager |
| `daniel.katz` | Warehouse manager |
| `yael.mizrahi` | Store keeper |
| `omer.shapiro` | Cashier |

The demo data is restored every night (`DEMO_RESET_CRON`), or at the next start if the server was asleep. Never put real data into a demo installation.
For real use set `SPRING_PROFILES_ACTIVE=prod` with `JWT_SECRET`, `ADMIN_USERNAME` and `ADMIN_PASSWORD`:
there is then no demo data, no demo login and no published API description.

## 14. API documentation

Swagger UI: <http://localhost:3000/swagger-ui/index.html> (off in `prod`, or with `API_DOCS=false`).
Also [docs/API.md](docs/API.md), [docs/openapi.json](docs/openapi.json) (92 operations) and a
[Postman collection](docs/SuperLee.postman_collection.json).

## 15. Project structure

| Path | Content |
| --- | --- |
| `dev/ApiLayer` | REST controllers and security |
| `dev/ServiceLayer`, `dev/DomainLayer`, `dev/DataLayer` | Business operations, rules and data access |
| `dev/PresentationLayer` | Console interface |
| `dev/config` | Application start, data source, demo data |
| `src/main/resources` | Configuration, migrations and demo data |
| `tests` | Backend tests |
| `frontend/src/features` | One folder per business area |
| `frontend/e2e` | Browser tests |
| `deploy` | Deployment related files |
| `docs` | API, deployment and publication guides, screenshots |

## 16. Academic origins and credits

SuperLee began as "ADSS Group Q", a team project of the course Analysis and Design of Software
Systems at Ben-Gurion University of the Negev. The original system (inventory, suppliers,
deliveries and employees modules, console interface and database schema) was designed and built
jointly by all members of the group. The tag `academic-baseline` marks that starting point.
See [CREDITS.md](CREDITS.md).

## 17. Independent modernization

Everything after `academic-baseline` was added by Roi Bublil, with AI assistance (Claude Code):
the web client, REST API, authentication and permissions, database migrations and fixes,
automated tests, containers and CI.

## 18. Known limitations

- Stock, suppliers and orders belong to a branch; a user works with those of their own branch.
- After signing out, an already issued access token stays valid until it expires (15 minutes).
- The limit on failed logins is kept in memory, so it applies to a single API instance.
- Notifications are refreshed when the user acts or navigates, not pushed by the server.
- There is no "forgot password" flow. The interface is in English only.
- Accessibility was built in (labels, keyboard alternatives, contrast) but not audited by an expert.
- The console interface is only verified to start; the web client is the maintained interface.
