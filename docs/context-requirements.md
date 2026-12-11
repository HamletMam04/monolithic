# Context & Requirements — Restaurant Order Manager

## 1. Problem statement

Small and medium restaurants often track orders on paper tickets or in disconnected tools.
This causes recurring problems:

- **Lost or misread orders** — handwritten tickets are hard to read, and add-ons ("extra cheese",
  "large size") get forgotten.
- **No shared view of order status** — waiters walk to the kitchen to ask "is table 5 ready?".
- **Inconsistent pricing** — discounts (happy hour, loyalty, large orders) are calculated by hand
  and applied inconsistently.
- **No history** — managers cannot see which orders were cancelled or how long they took.

The **Restaurant Order Manager** is a single deployable back-end application (a *monolith*)
exposing a REST API. It lets staff manage the menu, place customised orders, apply a pricing
rule, and move each order through a well-defined lifecycle while notifying interested parties.

## 2. Scope

| In scope (Part 1) | Out of scope (Part 1) |
|---|---|
| Menu management (create, list, enable/disable items) | Authentication / authorisation (all callers are trusted staff) |
| Placing orders with add-ons | Online payment processing |
| Pricing strategies / discounts | Table reservations |
| Order lifecycle (placed → preparing → ready → served, or cancelled) | Inventory / stock tracking |
| Status-change notifications (in-process) | Real e-mail / SMS delivery (notifications are logged and stored in memory) |
| Order queries (by id, by status) | Front-end UI (the API is used via HTTP clients / tests) |

## 3. Stakeholders and users

| Actor | Description | Main goals |
|---|---|---|
| **Waiter** | Takes orders at the table | Browse menu, place orders with add-ons, choose a discount, cancel orders, mark orders as served |
| **Kitchen Staff** | Prepares food | See new orders, mark them *preparing* and *ready* |
| **Manager** | Runs the restaurant | Maintain the menu, view all orders and their status |
| **Customer** *(secondary actor)* | Eats the food | Receives status notifications (e.g. "your order is ready") — does not call the API directly |
| **University examiner** *(stakeholder)* | Grades the project | Clear architecture, ≥ 7 identifiable design patterns, tests, documentation |

## 4. Functional requirements

IDs are referenced from use cases ([use-cases.md](use-cases.md)) and the design-pattern table
([design-patterns.md](design-patterns.md)) for traceability.

### 4.1 Menu

| ID | Requirement |
|---|---|
| FR-1 | The system shall let a manager create a menu item with a name, a category (`MAIN`, `DRINK`, `DESSERT`) and a base price > 0. |
| FR-2 | The system shall create the correct kind of menu item for each category, each with its own set of allowed add-ons. |
| FR-3 | The system shall list all menu items, optionally only those that are available. |
| FR-4 | The system shall let a manager mark a menu item available or unavailable. Unavailable items cannot be ordered. |
| FR-5 | The system shall pre-load a small sample menu on start-up. |

### 4.2 Orders

| ID | Requirement |
|---|---|
| FR-6 | The system shall let a waiter place an order for a table number (1–50) with one or more order lines (menu item + quantity ≥ 1). |
| FR-7 | Each order line may have zero or more add-ons (`EXTRA_CHEESE`, `EXTRA_SAUCE`, `LARGE_SIZE`). Each add-on increases the line's unit price and must be allowed for that item's category. |
| FR-8 | The system shall give every order a unique, human-readable order number (e.g. `ORD-0001`). |
| FR-9 | The system shall calculate subtotal, discount and total for an order using the selected pricing strategy: `STANDARD` (no discount), `HAPPY_HOUR` (20 % off drinks), `LOYALTY` (10 % off everything), `BULK` (15 % off when the subtotal ≥ 100.00). |
| FR-10 | The system shall reject an order that has no lines, references an unknown or unavailable menu item, or uses an add-on not allowed for the item. |
| FR-11 | The system shall return an order by id, and list orders optionally filtered by status. |

### 4.3 Order lifecycle

| ID | Requirement |
|---|---|
| FR-12 | A new order shall start in status `PLACED`. |
| FR-13 | Allowed transitions: `PLACED → PREPARING → READY → SERVED`; `PLACED → CANCELLED`; `PREPARING → CANCELLED`. |
| FR-14 | Any other transition (e.g. `SERVED → PREPARING`, cancelling a `READY` order) shall be rejected with a clear error, and the order shall stay unchanged. |

### 4.4 Notifications

| ID | Requirement |
|---|---|
| FR-15 | Whenever an order is placed or changes status, the system shall notify all registered listeners: kitchen display, customer notifier and audit log. |
| FR-16 | The system shall let staff retrieve the notifications sent for a given order (in-memory, for demonstration and testing). |

## 5. Non-functional requirements

| ID | Category | Requirement |
|---|---|---|
| NFR-1 | Technology | Java 21, Spring Boot 3, Maven, Spring Data JPA, H2 in-memory database. |
| NFR-2 | Deployability | One executable JAR (`mvn spring-boot:run` or `java -jar`), no external services required. |
| NFR-3 | Maintainability | Layered architecture (controller → service → domain → repository); at least 7 explicit GoF / enterprise design patterns in project code. |
| NFR-4 | Testability | Domain logic is plain Java and can be unit tested without Spring. Unit tests with JUnit 5 + Mockito; acceptance tests with Cucumber. Target ≥ 80 % line coverage on `domain` and `service` packages. |
| NFR-5 | Correctness of money | All amounts use `BigDecimal`, scale 2, rounding `HALF_UP`. Never `double`. |
| NFR-6 | API usability | JSON REST API; consistent error body `{timestamp, status, error, message, path}`; HTTP 400 for invalid input, 404 for unknown resources, 409 for illegal state transitions. |
| NFR-7 | Performance | Typical request handled in < 200 ms on a developer laptop with ≤ 1 000 orders in memory. |
| NFR-8 | Observability | Every status change is written to the application log by the audit listener. |
| NFR-9 | Thread safety | Order number generation must be safe under concurrent requests. |
| NFR-10 | Documentation | Requirements, use cases, architecture, UML (Mermaid), pattern justification, refactoring summary and AI-prompt log are kept in `docs/`. |

## 6. Assumptions & constraints

- All API callers are trusted restaurant staff on an internal network (no login in Part 1).
- H2 is in-memory: data is lost on restart. This is acceptable for a demonstrator.
- The order-number counter is also in memory and restarts at `0001` with the database — consistent, because both are reset together.
- Prices are in a single currency; no tax calculation.
- The domain model is kept free of web concerns so that business rules can be tested without
  HTTP or a database, and so the API layer can change without touching them.
