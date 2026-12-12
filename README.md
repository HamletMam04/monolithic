# Restaurant Order Manager — Part 1 (Monolith)

A university final-project back end for managing restaurant orders. Staff can maintain a menu,
place orders with add-ons, apply discounts, and move each order through its lifecycle
(placed → preparing → ready → served, or cancelled). The kitchen, the customer and an audit
log are notified of every change.

Part 1 is a **monolith**: one Spring Boot application, one Maven module, one in-memory
database, deployed as a single JAR.

> **Status:** Step 4 complete: refactored code (`v2-refactored`), 10 design patterns, 171 passing tests.

## Tech stack

| Concern | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3 (Web, Validation, Data JPA) |
| Build | Maven |
| Database | H2 (in-memory) |
| Unit tests | JUnit 5, Mockito |
| Acceptance tests | Cucumber (Gherkin `.feature` files) |
| Diagrams | Mermaid (rendered by GitHub / VS Code) |

## Design patterns (10)

Builder · Factory Method · Singleton · Decorator · Facade · State · Strategy · Observer ·
Repository · Template Method (added during refactoring). See
[docs/design-patterns.md](docs/design-patterns.md) for where each one is in the code, why it
was chosen, and which tests cover it.

## Documentation

| Document | Contents |
|---|---|
| [Context & requirements](docs/context-requirements.md) | Problem, actors, FR / NFR |
| [Use cases](docs/use-cases.md) | UC-1 … UC-8 with main and alternative flows |
| [Architecture](docs/architecture.md) | Layers, packages, REST API, request flow, test strategy |
| [Class diagrams](docs/uml/class-diagram.md) | Overview + one diagram per pattern |
| [Sequence: place order](docs/uml/sequence-place-order.md) | UC-4 end to end |
| [State diagram](docs/uml/state-diagram.md) | Order lifecycle + transition table |
| [Use-case diagram](docs/uml/use-case-diagram.md) | Actors and use cases |
| [Design patterns](docs/design-patterns.md) | Pattern justification |
| [Prompts log](docs/prompts.md) | AI prompts used in the project |
| [Refactoring summary](docs/refactoring.md) | Six refactorings with before / after / benefit and evidence |

## Package structure

```
com.restaurant.ordermanager
├── OrderManagerApplication
├── api/                 Controller layer: MenuController, OrderController, dto/, error/
├── service/             Service layer: OrderService «Facade», MenuService, AfterCommitEventPublisher
├── domain/
│   ├── menu/            MenuItem (+ MainDish, Drink, Dessert), MenuItemFactory «Factory»
│   ├── Money            the one money rule (2 decimals, HALF_UP)
│   ├── order/           Order, OrderLine, OrderBuilder «Builder», OrderNumberGenerator «Singleton»
│   ├── order/state/     OrderState + 5 states «State»
│   ├── order/addon/     OrderItemComponent, AddOnDecorator + 3 decorators «Decorator»
│   ├── pricing/         PricingStrategy + 4 strategies, resolver «Strategy», PercentageDiscountPricing «Template Method»
│   ├── notification/    OrderEventPublisher, OrderStatusListener + 3 listeners «Observer»
│   ├── repository/      OrderRepository, MenuItemRepository «Repository» (interfaces)
│   └── exception/       Domain exceptions
├── persistence/         JPA implementations of the repository interfaces
└── config/              SampleMenuLoader (seed data)
```

See [docs/architecture.md §2](docs/architecture.md#2-package-structure) for the full
file-level tree, including tests.

## API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/menu?availableOnly=true` | Browse menu |
| POST | `/api/menu` | Add menu item |
| PATCH | `/api/menu/{id}/availability` | Enable/disable item |
| POST | `/api/orders` | Place order |
| GET | `/api/orders?status=PLACED` | List orders |
| GET | `/api/orders/{id}` | Order detail |
| GET | `/api/orders/{id}/notifications` | Notifications sent for an order |
| POST | `/api/orders/{id}/start-preparing` · `/mark-ready` · `/serve` · `/cancel` | Lifecycle transitions |

## Setup and running

**Prerequisites:** JDK 21 and Maven 3.9+.

```bash
mvn spring-boot:run          # starts on http://localhost:8080 with a sample menu (ids 1–8)
mvn package                  # builds target/restaurant-order-manager-1.0.0.jar
java -jar target/restaurant-order-manager-1.0.0.jar
```

If Maven runs on a newer JDK than 21 (check with `mvn -version`), point it at JDK 21 first, e.g.
on macOS: `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`.

## Using the UI

The web UI is served by the same Spring Boot app (no separate front-end build or server).

```bash
mvn package
java -jar target/restaurant-order-manager-1.0.0.jar
# open http://localhost:8080
```

| Page | What you can do |
|---|---|
| Dashboard | Orders by status, kitchen queue with the next action, recent orders, menu stats |
| Menu | Filter by category / available only, search, add an item, toggle availability |
| New order | Table, customer, pricing type, lines with quantity and the add-ons each item allows; shows the server's subtotal, discount and total |
| Orders | Filter by status, open an order by id, run the next lifecycle step from the list |
| Order detail | Lines and prices, lifecycle progress, only the actions valid for the current status, customer notification log |

Every action shows a loading state and a toast; API errors (validation, 404, 409 invalid
transition) show the server's `ErrorResponse` message. Kitchen and audit notifications are written to
the application log (they have no API), so the UI shows the customer notification log only.

The front end is plain HTML/CSS/ES modules in
[src/main/resources/static](src/main/resources/static): `js/api.js` (REST client),
`js/domain.js` (enums and transition table mirrored from the Java code), `js/components/`,
`js/pages/`, `css/`. Lucide icons v0.468.0 are vendored in `static/vendor/`, so the UI also
works offline.

## Trying the API directly

- **Try the API:** open [api-demo.http](api-demo.http) in VS Code (REST Client extension) or
  IntelliJ and send the requests in order. They walk through every use case.
- **H2 console:** `http://localhost:8080/h2-console`. Use JDBC URL `jdbc:h2:mem:orders`, user `sa` and
  an empty password.

## Tests

```bash
mvn test        # 171 tests: JUnit 5 + Mockito unit/web/repository tests and 31 Cucumber scenarios
```

| Report | Location |
|---|---|
| Test results | console, plus `target/surefire-reports/` |
| Acceptance scenarios (HTML) | `target/cucumber-report.html` |
| Code coverage (JaCoCo) | `target/site/jacoco/index.html` (99.0 % lines) |

Feature files (plain-language specifications of the use cases) are in
[src/test/resources/features](src/test/resources/features). The test strategy is described in
[docs/architecture.md §6](docs/architecture.md#6-testing-strategy).

## Project roadmap

1. **Design**: requirements, use cases, architecture, UML, patterns ✅
2. **v1 code**: implementation, tagged `v1-initial` ✅
3. **Tests**: JUnit 5 + Mockito unit tests, Cucumber acceptance tests ✅
4. **Refactor**: improvements with a before/after refactoring summary, tagged `v2-refactored` ✅
