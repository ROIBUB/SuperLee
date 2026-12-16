# SuperLee – Retail Management System

A web application that runs the back office of a supermarket chain: staff and weekly
shifts, stock, suppliers, purchase orders and truck deliveries, connected into one flow
from a shortage on the shelf to the goods arriving back.

![Dashboard](docs/screenshots/dashboard.png)

SuperLee started as an academic team project and was continued independently into a
full-stack application. See [Academic background and credits](#academic-background-and-credits).

## Features

- **Dashboard** with live figures, stock received and sold, delivery status, pending actions and recent activity.
- **Employees**: hiring, dismissal, roles, salaries, contracts and driving licences; branches and roles.
- **Shifts**: weekly schedule with drag and drop (and a menu alternative), staffing needs per role,
  availability reported by employees, publication.
- **Inventory**: products, stock in store and warehouse, shortages, defective items, discounts and sales.
- **Suppliers and orders**: catalogs, quantity agreements, shortage orders, periodic orders, goods receipt.
- **Logistics**: a five step delivery wizard that checks supply days, truck load, licences and double booking;
  dispatch, arrival per branch, completion.
- **Notifications** that link to the screen they are about, filtered by permission.
- Role based access, light and dark themes, layouts for phone, tablet and desktop.
- A demo mode: choose a role without an account; the data is restored every night.

| Weekly schedule | Delivery wizard |
| --- | --- |
| ![Schedule](docs/screenshots/schedule.png) | ![Delivery wizard](docs/screenshots/delivery-wizard.png) |

| Sign in | Dark theme | Phone |
| --- | --- | --- |
| ![Login](docs/screenshots/login.png) | ![Dark dashboard](docs/screenshots/dashboard-dark.png) | ![Phone](docs/screenshots/mobile.png) |

## Stack

| Layer | Technology |
| --- | --- |
| Web client | React 19, TypeScript (strict), Vite, Tailwind CSS 4, Radix UI, TanStack Query and Table, React Hook Form, Zod, Recharts, dnd-kit |
| API | Java 17, Spring Boot 4.1, Spring Security (JWT, BCrypt), Bean Validation, springdoc OpenAPI |
| Data | PostgreSQL 17, JDBC (no ORM), HikariCP, Flyway |
| Tests | JUnit 5, Testcontainers, MockMvc, Vitest, Testing Library, Playwright |
| Delivery | Docker Compose, nginx, GitHub Actions |

## Architecture

```mermaid
flowchart LR
  B[Browser] --> N[nginx<br/>static client]
  N -- /api --> A[ApiLayer<br/>REST, security]
  A --> S[ServiceLayer<br/>transactions]
  S --> D[DomainLayer<br/>business rules]
  D --> J[DataLayer<br/>JDBC]
  A -- read models --> J
  J --> P[(PostgreSQL)]
  C[Console client] --> S
```

The academic layers (`DomainLayer`, `DataLayer`, `ServiceLayer`, `PresentationLayer`) are kept.
The REST API is a layer on top of them, and the original console interface still runs with the `cli` profile.

## Database

Flyway migrations in `src/main/resources/db/migration` create these areas:

| Schema | Content |
| --- | --- |
| `employees` | Branches, employees, roles, licences, weekly shifts and availability |
| `deliveries` | Trucks, delivery requests, deliveries, weekly driver and truck assignments |
| `branch_<n>` | Stock, products, suppliers, orders and sales of one branch |
| `operations` and account tables | Sessions, activity log, notification reads, demo marker |

## The supply flow

1. A product falls below its minimum quantity.
2. **Order missing products** creates orders from the cheapest suppliers.
3. The orders wait for transport; the delivery wizard books a truck and a driver.
4. The delivery leaves, and its arrival is recorded for each branch.
5. The goods are received with their expiry dates and added to the stock.
6. The delivery is completed, which releases the truck and the driver.

## Run with Docker

Requirements: Docker.

```sh
cp .env.example .env      # then set DB_PASSWORD
docker compose up --build --wait
```

Open <http://localhost:3000>. The default profile is `demo`: fictitious data and one click logins.
The web client and the database listen on `127.0.0.1` only.
`docker compose down` keeps the data; `docker compose down -v` deletes it.

### Demo accounts

Use **Explore Demo** and choose a role; no password is needed. To try the sign in form, use
`admin` with the password `admin`. These open accounts are why the demo profile must never hold real data.

| User | Role |
| --- | --- |
| `admin` | All business modules |
| `maya.cohen` | Store manager |
| `noa.levi` | HR manager |
| `amir.haddad` | Transport manager |
| `daniel.katz` | Warehouse manager |
| `yael.mizrahi` | Store keeper |
| `omer.shapiro` | Cashier |

### Production profile

Set `SPRING_PROFILES_ACTIVE=prod`, `JWT_SECRET` (32 random characters or more), `ADMIN_USERNAME`
and `ADMIN_PASSWORD` (12 characters or more). The first administrator is created when the database
has no employees. There is no demo data, no demo login and no published API description.

## Development

Requirements: JDK 17, Node 24, Docker.

```sh
docker compose up -d --wait db
./mvnw package -DskipTests
java -jar target/superlee-2.0.0.jar                   # API on :8081, profile from .env
cd frontend && npm install && npm run dev              # client on :5173
```

For the console interface use the profile `cli`.

## API

Swagger UI is served at <http://localhost:3000/swagger-ui/index.html> (not in `prod`).
See also [docs/API.md](docs/API.md), [docs/openapi.json](docs/openapi.json) and the
[Postman collection](docs/SuperLee.postman_collection.json).

## Tests

```sh
./mvnw verify                                  # unit and integration tests, temporary PostgreSQL
cd frontend && npm test                        # component tests
npm run typecheck && npm run lint
E2E_BASE_URL=http://localhost:3000 npm run e2e # against a FRESH demo stack: the tests change data
```

Before the first browser test run: `npx playwright install chromium`.

## Structure

| Path | Content |
| --- | --- |
| `dev/ApiLayer` | REST controllers and security |
| `dev/ServiceLayer`, `dev/DomainLayer`, `dev/DataLayer` | Business operations, rules and data access |
| `dev/PresentationLayer` | Console interface |
| `src/main/resources` | Configuration, migrations and demo data |
| `tests` | Backend tests |
| `frontend/src/features` | One folder per business area |
| `frontend/e2e` | Browser tests |

## Known limitations

- Stock, suppliers and orders are per branch; a user works with those of their own branch.
- English only. Date fields are the browser's native date inputs.
- Notifications are refreshed when the user acts or navigates, not pushed by the server.
- The limit on failed logins is kept in memory, so it applies to a single API instance.
- There is no "forgot password" flow.
- Accessibility was built in (labels, keyboard alternatives) but not audited.
- The console interface is only verified to start; the web client is the maintained interface.

More in [FINAL_IMPLEMENTATION_REPORT.md](FINAL_IMPLEMENTATION_REPORT.md).

## Academic background and credits

SuperLee began as "ADSS Group Q", a team project of the course Analysis and Design of Software
Systems at Ben-Gurion University of the Negev. The original system was designed and built jointly
by all members of the group. The web application, REST API, security, tests and infrastructure
described here were added afterwards by Roi Bublil. See [CREDITS.md](CREDITS.md).
