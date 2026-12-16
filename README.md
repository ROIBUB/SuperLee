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

## Structure

| Path | Content |
| --- | --- |
| `dev/PresentationLayer` | Console menus and entry point |
| `dev/ServiceLayer` | Services used by the menus |
| `dev/DomainLayer` | Business logic and repositories |
| `dev/DataLayer` | JDBC data access |
| `dev/DTO` | Data transfer objects |
| `src/main/resources` | Configuration and SQL |
