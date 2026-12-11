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
| Simplicity | A monolith with layers is the simplest architecture that satisfies the requirements; it is also the natural starting point before splitting into services in Part 2. |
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
│   └── MenuService.java                      menu use cases (uses MenuItemFactory)
│
├── domain/                                   ── DOMAIN LAYER
│   ├── menu/
│   │   ├── MenuItem.java                     abstract @Entity (single-table inheritance)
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
│   ├── pricing/                              «Strategy»
│   │   ├── PricingStrategy.java              interface
│   │   ├── PricingResult.java                record(subtotal, discount, total)
│   │   ├── StandardPricing.java, HappyHourPricing.java,
│   │   │   LoyaltyPricing.java, BulkOrderPricing.java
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
│       ├── InvalidOrderException.java
│       └── InvalidStateTransitionException.java
│
├── persistence/                              ── REPOSITORY LAYER (implementations)
│   ├── SpringDataOrderJpaRepository.java     extends JpaRepository<Order, Long>
│   ├── SpringDataMenuItemJpaRepository.java
│   ├── JpaOrderRepository.java               implements domain OrderRepository
│   └── JpaMenuItemRepository.java            implements domain MenuItemRepository
│
└── config/
    └── SampleMenuLoader.java                 CommandLineRunner: seeds menu via factory (FR-5)

src/main/resources/application.yml            H2 + JPA settings

src/test/java/com/restaurant/ordermanager/
├── domain/…                                  pure unit tests (no Spring)
├── service/OrderServiceTest.java             Mockito: mocks repositories + publisher
├── api/…                                     @WebMvcTest controller slice tests
└── acceptance/
    ├── CucumberTest.java                     JUnit Platform suite runner
    ├── CucumberSpringConfig.java             @CucumberContextConfiguration + @SpringBootTest
    └── steps/…                               step definitions
src/test/resources/features/
    ├── menu.feature
    ├── place_order.feature
    ├── order_lifecycle.feature
    └── pricing.feature
```

## 3. REST API (planned)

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

## 4. Request-to-response flow: `POST /api/orders`

The detailed sequence diagram is in [uml/sequence-place-order.md](uml/sequence-place-order.md).
Step by step:

1. **HTTP → Controller.** Spring deserialises the JSON body into a `CreateOrderRequest` record.
   `@Valid` triggers Bean Validation (table number range, non-empty lines, quantity ≥ 1).
   Failure → `MethodArgumentNotValidException` → `GlobalExceptionHandler` → **400**.
2. **Controller → Service.** `OrderController` calls
   `orderService.placeOrder(request.toCommand())`. The DTO is converted into a service-layer
   `PlaceOrderCommand` so the service never depends on the API layer above it.
   The controller knows nothing else.
3. **Service (Facade) orchestrates**, inside one `@Transactional` method:
   1. For each line: `menuItemRepository.findById(id)` → **404** if missing;
      `menuItem.isAvailable()` → **400** if not.
   2. For each requested add-on: `menuItem.allows(addOn)` → **400** if not; then
      `component = addOn.decorate(component)` builds the decorator chain
      (`BaseOrderItem` → `ExtraCheeseDecorator` → `LargeSizeDecorator` …).
   3. `pricingStrategyResolver.resolve(pricingType)` returns a `PricingStrategy`.
   4. `new OrderBuilder().table(n).customer(name).line(component, qty)….pricing(strategy).build()`
      validates the order, gets the next number from `OrderNumberGenerator.getInstance()`,
      sets the initial state `PLACED`, and asks the strategy for subtotal/discount/total.
   5. `orderRepository.save(order)` → `JpaOrderRepository` → Spring Data → H2.
   6. `orderEventPublisher.publish(new OrderStatusChangedEvent(…, null → PLACED))` calls every
      subscribed `OrderStatusListener`.
4. **Service → Controller.** The saved `Order` is returned; the controller maps it to an
   `OrderResponse` DTO (entities are never serialised directly — avoids lazy-loading issues and
   keeps the API contract stable).
5. **Controller → HTTP.** `ResponseEntity.created(uri).body(response)` → **201** + JSON.

Status changes (`/start-preparing` etc.) follow the same path, except step 3 becomes:
load order → `order.startPreparing()` (asks its `OrderState` for the next status) → save →
publish. All four transitions share one private `OrderService.changeStatus(id, action)` method.
An illegal transition throws `InvalidStateTransitionException` → **409**; because the exception
is thrown before saving, the transaction rolls back and no event is published.

## 5. Cross-cutting concerns

| Concern | Approach |
|---|---|
| Validation | Bean Validation on DTOs (shape); domain checks in `OrderBuilder`, `MenuItem`, `OrderState` (business rules). |
| Errors | Domain throws specific exceptions; `GlobalExceptionHandler` maps them to HTTP status + `ErrorResponse`. |
| Transactions | `@Transactional` on service methods (one use case = one transaction). |
| Logging | SLF4J; `AuditLogListener` logs every status change. |
| Money | `BigDecimal`, scale 2, `RoundingMode.HALF_UP`. |
| Configuration | `application.yml`: H2 in-memory URL, `spring.jpa.hibernate.ddl-auto=create-drop`, H2 console enabled for demos. |

## 6. Testing strategy

Run everything with `mvn test`: **157 tests** (126 JUnit tests + 31 Cucumber scenarios).
Line coverage is 98.8 % (JaCoCo report: `target/site/jacoco/index.html`), and the Cucumber
HTML report is written to `target/cucumber-report.html`.

| Level | Tool | Test classes / files | What is tested | Spring context? |
|---|---|---|---|---|
| Unit: domain | JUnit 5 | `MenuItemFactoryTest`, `AddOnDecoratorTest`, `OrderStateTest`, `OrderTest`, `OrderBuilderTest`, `OrderNumberGeneratorTest`, `PricingStrategyTest`, `PricingStrategyResolverTest`, `OrderEventPublisherTest`, `ConcreteListenersTest` | One or more classes per pattern: factory output, decorator stacking, **all 20 cells** of the state transition table, builder validation, singleton uniqueness under 8 threads, each pricing rule including rounding and the BULK boundary, observer fan-out and failure isolation | No |
| Unit: service | JUnit 5 + Mockito | `OrderServiceTest`, `MenuServiceTest`, `PlaceOrderCommandTest` | Facade orchestration with mocked repositories, publisher and log. For example: an illegal transition is **not** saved and **not** published, and an unknown item never reaches `save()` | No |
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
