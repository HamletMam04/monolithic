# Architecture — Restaurant Order Manager (Monolith)

## 1. Architectural style

The application is a **layered monolith**: one Spring Boot process, one Maven module, one
database. Code is split into four layers. Each layer may only call the layer directly below it
(or the domain, which every layer can see).

```mermaid
flowchart TB
    Client["HTTP client<br/>(Postman, curl, Cucumber tests)"]
    subgraph App["Spring Boot application (single JAR)"]
        direction TB
        C["<b>Controller layer</b><br/>api.*<br/>REST endpoints, DTOs, validation, error mapping"]
        S["<b>Service layer</b><br/>service.*<br/>Facade: use-case orchestration, transactions"]
        D["<b>Domain layer</b><br/>domain.*<br/>Entities, business rules, patterns<br/>(State, Builder, Decorator, Strategy, Factory, Observer)"]
        R["<b>Repository layer</b><br/>persistence.*<br/>Spring Data JPA adapters"]
    end
    DB[("H2 in-memory DB")]

    Client -->|JSON over HTTP| C
    C --> S
    S --> D
    S -->|via domain repository interfaces| R
    R --> DB
```

### Why layered?

| Reason | Explanation |
|---|---|
| Separation of concerns | HTTP details (status codes, JSON) never leak into business rules, and SQL never leaks into controllers. |
| Testability | The domain is plain Java: state transitions, pricing and decorators can be unit tested without starting Spring or a database. |
| Simplicity | A monolith with layers is the simplest architecture that satisfies the requirements: one process, one deployment, one database, and no network calls between components. |
| Examinability | Each design pattern lives in an obvious package, so it is easy to point at. |

### Layer rules

1. **Controllers** only talk to service classes. They convert DTOs ↔ domain objects and never
   contain business rules.
2. **Services** coordinate a use case: load data through repository interfaces, call domain
   objects, save, publish events. They own the transaction (`@Transactional`).
3. **Domain** contains the business rules. It depends on nothing above it. It defines the
   **repository interfaces** it needs (`OrderRepository`, `MenuItemRepository`).
4. **Persistence** implements those interfaces with Spring Data JPA.

> **Pragmatic trade-off:** the domain entities (`Order`, `MenuItem`, `OrderLine`) carry JPA
> annotations (`@Entity`, `@Id`, …). A "pure" hexagonal design would map separate persistence
> entities, but that doubles the number of classes for little benefit in a course-sized monolith.
> Annotations are metadata only; the domain still has no dependency on Spring services or on the
> web layer, and unit tests can still create entities with `new`.

## 2. Package structure

Base package: `com.restaurant.ordermanager`

```
src/main/java/com/restaurant/ordermanager/
├── OrderManagerApplication.java              Spring Boot entry point
│
├── api/                                      ── CONTROLLER LAYER
│   ├── MenuController.java                   /api/menu endpoints
│   ├── OrderController.java                  /api/orders endpoints
│   ├── dto/
│   │   ├── CreateMenuItemRequest.java        (Java records, with Bean Validation)
│   │   ├── AvailabilityRequest.java
│   │   ├── MenuItemResponse.java
│   │   ├── CreateOrderRequest.java
│   │   ├── OrderLineRequest.java
│   │   ├── OrderResponse.java
│   │   ├── OrderLineResponse.java
│   │   └── NotificationResponse.java
│   └── error/
│       ├── GlobalExceptionHandler.java       @RestControllerAdvice → ErrorResponse
│       └── ErrorResponse.java
│
├── service/                                  ── SERVICE LAYER
│   ├── OrderService.java                     «Facade» for all order use cases
│   ├── PlaceOrderCommand.java                service-layer input (keeps service independent of api DTOs)
│   ├── AfterCommitEventPublisher.java        sends events only after the DB commit (R1)
│   └── MenuService.java                      menu use cases (uses MenuItemFactory)
│
├── domain/                                   ── DOMAIN LAYER
│   ├── Money.java                            the one money rule: 2 decimals, HALF_UP (R2)
│   ├── menu/
│   │   ├── MenuItem.java                     abstract @Entity; toOrderItem() checks rules + decorates (R5)
│   │   ├── MainDish.java / Drink.java / Dessert.java
│   │   ├── MenuCategory.java                 enum MAIN, DRINK, DESSERT
│   │   └── MenuItemFactory.java              «Factory Method»
│   ├── order/
│   │   ├── Order.java                        @Entity, aggregate root, State context
│   │   ├── OrderBuilder.java                 «Builder»
│   │   ├── OrderLine.java                    @Entity, price snapshot of one line
│   │   ├── OrderStatus.java                  enum PLACED … CANCELLED (persisted)
│   │   └── OrderNumberGenerator.java         «Singleton»
│   ├── order/state/                          «State»
│   │   ├── OrderState.java                   interface
│   │   ├── PlacedState.java, PreparingState.java, ReadyState.java,
│   │   │   ServedState.java, CancelledState.java
│   │   └── OrderStates.java                  maps OrderStatus → OrderState instance
│   ├── order/addon/                          «Decorator»
│   │   ├── OrderItemComponent.java           interface: description(), unitPrice()
│   │   ├── BaseOrderItem.java                concrete component (wraps MenuItem)
│   │   ├── AddOnDecorator.java               abstract decorator
│   │   ├── ExtraCheeseDecorator.java, ExtraSauceDecorator.java, LargeSizeDecorator.java
│   │   └── AddOn.java                        enum; each constant knows how to decorate
│   ├── pricing/                              «Strategy» + «Template Method»
│   │   ├── PricingStrategy.java              interface
│   │   ├── PercentageDiscountPricing.java    abstract template: final calculate() (R3)
│   │   ├── PricingResult.java                record(subtotal, discount, total)
│   │   ├── StandardPricing.java              implements PricingStrategy directly
│   │   ├── HappyHourPricing.java, LoyaltyPricing.java, BulkOrderPricing.java   extend the template
│   │   ├── PricingType.java                  enum STANDARD, HAPPY_HOUR, LOYALTY, BULK
│   │   └── PricingStrategyResolver.java      picks the strategy for a PricingType
│   ├── notification/                         «Observer»
│   │   ├── OrderStatusListener.java          observer interface
│   │   ├── OrderEventPublisher.java          subject (subscribe / unsubscribe / publish)
│   │   ├── OrderStatusChangedEvent.java      record(orderId, orderNumber, from, to, time)
│   │   ├── KitchenDisplayListener.java
│   │   ├── CustomerNotificationListener.java
│   │   ├── AuditLogListener.java
│   │   └── NotificationLog.java              in-memory store for FR-16
│   ├── repository/                           «Repository» (interfaces = domain ports)
│   │   ├── OrderRepository.java
│   │   └── MenuItemRepository.java
│   └── exception/
│       ├── ResourceNotFoundException.java    base class → one 404 handler
│       ├── OrderNotFoundException.java, MenuItemNotFoundException.java
│       ├── BusinessRuleException.java        base class → one 400 handler (R4)
│       ├── InvalidOrderException.java, InvalidMenuItemException.java
│       └── InvalidStateTransitionException.java   → 409
│
├── persistence/                              ── REPOSITORY LAYER (implementations)
│   ├── SpringDataOrderJpaRepository.java     extends JpaRepository<Order, Long>; @EntityGraph queries (R6)
│   ├── SpringDataMenuItemJpaRepository.java
│   ├── JpaOrderRepository.java               implements domain OrderRepository
│   └── JpaMenuItemRepository.java            implements domain MenuItemRepository
│
└── config/
    └── SampleMenuLoader.java                 CommandLineRunner: seeds menu via factory (FR-5)

src/main/resources/application.yml            H2 + JPA settings

src/test/java/com/restaurant/ordermanager/
├── TestData.java                             shared fixtures
├── domain/…                                  pure unit tests (no Spring), one or more per pattern
├── service/…                                 Mockito tests of the facade; AfterCommitEventPublisherTest (real transactions)
├── persistence/JpaOrderRepositoryTest.java   @DataJpaTest; asserts 1 SQL query per list (R6)
├── api/…                                     @WebMvcTest controller slice tests
└── acceptance/
    ├── CucumberTest.java                     JUnit Platform suite runner
    ├── CucumberSpringConfiguration.java      @CucumberContextConfiguration + @SpringBootTest
    ├── RestaurantApi.java                    scenario-scoped HTTP client
    └── steps/…                               step definitions
src/test/resources/features/
    ├── menu.feature
    ├── place_order.feature
    ├── order_lifecycle.feature
    └── pricing.feature
```

## 3. REST API

| Method & path | Use case | Success | Errors |
|---|---|---|---|
| `GET /api/menu?availableOnly=` | UC-3 | 200 | — |
| `POST /api/menu` | UC-1 | 201 | 400 |
| `PATCH /api/menu/{id}/availability` | UC-2 | 200 | 400, 404 |
| `POST /api/orders` | UC-4 | 201 | 400, 404 |
| `GET /api/orders?status=` | UC-8 | 200 | 400 |
| `GET /api/orders/{id}` | UC-8 | 200 | 404 |
| `GET /api/orders/{id}/notifications` | UC-8 | 200 | 404 |
| `POST /api/orders/{id}/start-preparing` | UC-5 | 200 | 404, 409 |
| `POST /api/orders/{id}/mark-ready` | UC-5 | 200 | 404, 409 |
| `POST /api/orders/{id}/serve` | UC-6 | 200 | 404, 409 |
| `POST /api/orders/{id}/cancel` | UC-7 | 200 | 404, 409 |

**Why one endpoint per transition** instead of `PATCH /status {status: "READY"}`? Each endpoint
maps 1-to-1 to a method on `OrderState`. The client expresses an *intent* ("start preparing"),
and the State pattern decides whether it is legal. A generic "set status" endpoint would push the
transition rules into the controller or service.

## 4. Request-to-response flow: `POST /api/orders` (final, refactored code)

The detailed sequence diagram is in [uml/sequence-place-order.md](uml/sequence-place-order.md).
Step by step, with the class that does each step:

1. **HTTP → Controller** (`OrderController.placeOrder`). Spring deserialises the JSON body into a
   `CreateOrderRequest` record. `@Valid` runs Bean Validation (table 1–50, non-empty lines,
   quantity ≥ 1). On failure, `MethodArgumentNotValidException` → `GlobalExceptionHandler`
   returns **400** with every invalid field listed.
2. **Controller → Service.** The controller calls `orderService.placeOrder(request.toCommand())`.
   The DTO becomes a service-layer `PlaceOrderCommand`, whose `Line` normalises add-ons into an
   `EnumSet` (fixed order), so the service never depends on the API layer.
3. **Service (Facade) orchestrates**, inside one `@Transactional` method (`OrderService.placeOrder`):
   1. `pricingStrategyResolver.resolve(pricingType)` picks the **Strategy** (`null` → STANDARD).
   2. A new **Builder** is started: `new OrderBuilder().table(n).customer(name).pricing(strategy)`.
   3. For each line: `menuItemRepository.findById(id)` (**Repository**) → **404** if missing. Then
      `menuItem.toOrderItem(addOns)` checks availability and allowed add-ons (→ **400**
      `InvalidOrderException`) and wraps the item in one **Decorator** per add-on. The decorated
      item is added with `builder.line(item, quantity)`, which freezes its description and unit
      price into an `OrderLine`.
   4. `builder.build()` validates the order, asks the strategy for subtotal/discount/total (the
      discount strategies share the **Template Method** in `PercentageDiscountPricing`, and all
      rounding goes through `Money`), takes the next number from the **Singleton**
      `OrderNumberGenerator`, and creates the `Order` in status `PLACED` (**State**).
   5. `orderRepository.save(order)` → `JpaOrderRepository` → Spring Data → `INSERT` into H2.
   6. `AfterCommitEventPublisher.publish(event)` *registers* the "order placed" event; nothing is
      sent yet.
4. **Commit.** When `placeOrder` returns, Spring's transaction proxy commits. Only then does
   the `afterCommit()` callback run `OrderEventPublisher.publish` (**Observer** subject), which calls
   `KitchenDisplayListener`, `CustomerNotificationListener` and `AuditLogListener`. If the
   transaction rolled back instead, the event is discarded.
5. **Service → Controller.** The saved `Order` is returned. `OrderResponse.from(order)` maps it to a
   DTO. Entities are never serialised directly, which keeps the API contract stable and avoids
   lazy-loading surprises (`open-in-view` is off).
6. **Controller → HTTP.** `ResponseEntity.created(location).body(response)` → **201 Created**,
   a `Location: /api/orders/{id}` header, and the JSON body.

**Status changes** (`POST /api/orders/{id}/start-preparing`, `/mark-ready`, `/serve`, `/cancel`)
all go through one private method, `OrderService.changeStatus(id, action)`:

1. `orderRepository.findById(id)` loads the order, its lines and add-ons in **one SQL query**
   (`@EntityGraph`), or returns **404**.
2. `order.startPreparing()` (etc.) asks the current `OrderState` object for the next status. An
   illegal action throws `InvalidStateTransitionException` → **409**. Nothing is saved, the
   transaction rolls back, and no event is ever published.
3. `save` → the `UPDATE` happens at commit, then the after-commit event, then **200** with the order.

**Reads** (`GET /api/orders`, `?status=`, `/{id}`) run in read-only transactions. Each is a single
query thanks to the entity graphs (refactoring R6).

## 5. Cross-cutting concerns

| Concern | Approach |
|---|---|
| Validation | Bean Validation on DTOs (shape); domain checks in `OrderBuilder`, `MenuItem`, `OrderState` (business rules). |
| Errors | Domain throws specific exceptions (`BusinessRuleException` → 400, `ResourceNotFoundException` → 404, `InvalidStateTransitionException` → 409); `GlobalExceptionHandler` is the only place that maps them to HTTP status + `ErrorResponse`. Unexpected exceptions stay 500. |
| Transactions | `@Transactional` on service methods (one use case = one transaction). Notifications are sent only after commit (`AfterCommitEventPublisher`). |
| Logging | SLF4J; `AuditLogListener` logs every status change. |
| Money | `BigDecimal`, scale 2, `RoundingMode.HALF_UP`, defined once in `domain/Money.java`. |
| Configuration | `application.yml`: H2 in-memory URL, `spring.jpa.hibernate.ddl-auto=create-drop`, H2 console enabled for demos. |

## 6. Testing strategy

Run everything with `mvn test`: **171 tests** (140 JUnit tests + 31 Cucumber scenarios).
Line coverage is 99.0 % (JaCoCo report: `target/site/jacoco/index.html`), and the Cucumber
HTML report is written to `target/cucumber-report.html`.

| Level | Tool | Test classes / files | What is tested | Spring context? |
|---|---|---|---|---|
| Unit: domain | JUnit 5 | `MoneyTest`, `MenuItemFactoryTest`, `MenuItemTest`, `AddOnDecoratorTest`, `OrderStateTest`, `OrderTest`, `OrderBuilderTest`, `OrderNumberGeneratorTest`, `PricingStrategyTest`, `PricingStrategyResolverTest`, `OrderEventPublisherTest`, `ConcreteListenersTest` | One or more classes per pattern: factory output, decorator stacking, **all 20 cells** of the state transition table, builder validation, singleton uniqueness under 8 threads, each pricing rule including rounding and the BULK boundary, observer fan-out and failure isolation | No |
| Unit: service | JUnit 5 + Mockito | `OrderServiceTest`, `MenuServiceTest`, `PlaceOrderCommandTest`, `AfterCommitEventPublisherTest` (real Spring transactions) | Facade orchestration with mocked repositories, publisher and log. For example: an illegal transition is **not** saved and **not** published, and an unknown item never reaches `save()` | No |
| Repository | `@DataJpaTest` + Hibernate statistics | `JpaOrderRepositoryTest` | Queries against a real embedded H2; listing/finding orders issues exactly **one** SQL statement | JPA only |
| Web slice | `@WebMvcTest` + MockMvc + `@MockitoBean` | `OrderControllerTest`, `MenuControllerTest` | URL mapping, JSON in/out, DTO → command conversion, validation → 400, not found → 404, illegal transition → 409 | MVC only |
| Acceptance | Cucumber + `@SpringBootTest(RANDOM_PORT)` | `menu.feature`, `place_order.feature`, `pricing.feature`, `order_lifecycle.feature` | Use cases UC-1 … UC-8 as Gherkin scenarios, sent over real HTTP to the full application with H2 | Full |

### How the acceptance tests are wired

- `CucumberTest` is a JUnit Platform `@Suite` that runs every `.feature` file in
  `src/test/resources/features`, so `mvn test` runs them together with the unit tests.
- `CucumberSpringConfiguration` starts the whole application once on a random port.
- `RestaurantApi` is the scenario's HTTP client and memory (`@ScenarioScope`: a new instance per
  scenario). Step classes in `acceptance.steps` share it within a scenario.
- Scenarios never change the sample menu items. Each scenario that needs an unavailable item
  creates its own, so scenarios are independent and can run in any order.

### Bug found by the tests

The first acceptance run showed that the description of a line with several add-ons changed
between runs ("Burger + large + extra cheese" vs "Burger + extra cheese + large"). Jackson
deserialised `addOns` into a `HashSet`, which has no defined iteration order, so the decorators
were applied in a random order. Prices were unaffected, because addition doesn't depend on order.
The fix normalises add-ons into an `EnumSet` (declaration order) in `PlaceOrderCommand.Line`.
`PlaceOrderCommandTest` and the happy-hour scenario, which now sends the add-ons in reverse
order, guard against regression.
