# SuperLee

Management system for a supermarket chain, covering four connected areas:

- **Inventory**: products, stock, discounts, sales and stock reports
- **Suppliers**: supplier catalogue, quantity discounts, supply and periodic orders
- **Deliveries**: delivery requests, trucks, drivers and delivery reports
- **Employees**: branches, roles, weekly shifts and availability

The project is written in Java 17 with plain JDBC and PostgreSQL, and is
currently operated through a console interface.

## Status

This repository is an independent continuation of an academic team project.
See [CREDITS.md](CREDITS.md) for its origin and the original team's contribution.
The `academic-baseline` tag marks the sanitized starting point.

## Running locally

Requirements: JDK 17 and Docker. Maven is downloaded by the wrapper.

1. Copy `.env.example` to `.env` and set `DB_PASSWORD` to a password of your choice.
2. Start the database: `docker compose up -d --wait`
3. Build: `./mvnw package -DskipTests` (on Windows: `mvnw.cmd package -DskipTests`)
4. Run: `java -jar target/adss-project-1.0-SNAPSHOT-jar-with-dependencies.jar`

PostgreSQL runs in its own container and volume (`superlee-db`) and listens only on
`127.0.0.1:5433`. On startup the application applies the Flyway migrations from
`src/main/resources/db/migration` and, if `DB_DEMO_DATA=true`, loads fictitious demo
data into an empty database. Demo dates are relative to the current week.

Demo users have a password equal to their username, for example:

| User | Main menu option |
| --- | --- |
| `e_1_b0_WarehouseManager` | 6, Warehouse Manager |
| `DriverManager_0` | 3, Delivery Manager |
| `e_1_b0_StoreKeeper` | 4, Store Keeper |
| `Hr_0` | 2, HR |

To start over with fresh demo data, run `docker compose down -v`. This deletes the
local SuperLee database only.

## Tests

`./mvnw verify` runs all tests against a temporary PostgreSQL container started by
Testcontainers. The development database is never touched.

## Core flow

A delivery request moves through `WAIT` → `ASSIGNED` → `SENT` → `ARRIVED`:

1. The warehouse manager generates supply orders from stock shortages.
2. The delivery manager plans a delivery: branch, driver, truck and orders.
3. The delivery is dispatched, and its arrival is reported for each branch.
4. The store keeper receives the goods, which updates the stock.
5. The delivery is completed, which releases the truck and the driver.

`tests/test/CoreFlowTest.java` covers the whole flow.

## Structure

| Path | Content |
| --- | --- |
| `dev/PresentationLayer` | Console menus and entry point |
| `dev/ServiceLayer` | Services used by the menus |
| `dev/DomainLayer` | Business logic and repositories |
| `dev/DataLayer` | JDBC data access |
| `dev/DTO` | Data transfer objects |
| `src/main/resources` | Configuration and SQL |
| `src/main/resources/db` | Schema migrations and demo data |
| `tests` | Automated tests |

## Known limitations

- A truck's licence class is derived from its maximum weight. Trucks of 12 tonnes and
  more need class `C1`, which no employee role has yet, so they cannot be assigned.
- Deliveries are always planned for the morning shift of the current day.
- Passwords are stored in plain text. They must be hashed before any public deployment.
- Operations that span inventory and deliveries are not one database transaction.
