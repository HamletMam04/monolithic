# Design Patterns — Justification

The project uses **9 design patterns**, all as explicit classes or interfaces in project code
(not only Spring's implicit behaviour). Base package: `com.restaurant.ordermanager`.
UML for each pattern: [uml/class-diagram.md](uml/class-diagram.md).

## Summary table

| # | Pattern | Category | Package / classes | Why it fits | Req. |
|---|---|---|---|---|---|
| 1 | **Builder** | Creational | `domain.order.OrderBuilder` → `Order` | An order has many parts (table, optional customer, many lines, pricing) and must be valid when built (≥ 1 line, table set, number assigned, totals calculated). A fluent builder avoids a long constructor, makes optional fields explicit, and checks everything once in `build()`, so an invalid `Order` can never exist. | FR-6, FR-8, FR-10 |
| 2 | **Factory Method** | Creational | `domain.menu.MenuItemFactory` → `MainDish`, `Drink`, `Dessert` (subclasses of abstract `MenuItem`) | The category decides which subclass is created and so which add-ons are allowed. Callers (`MenuService`, `SampleMenuLoader`) ask for "a DRINK called Cola" without knowing the concrete class. Adding a category means one new subclass and one new `case`, and callers do not change. | FR-1, FR-2, FR-5 |
| 3 | **Singleton** | Creational | `domain.order.OrderNumberGenerator` (private constructor, `static getInstance()`, `AtomicLong`) | Order numbers must be unique across the whole application, so there must be exactly one counter. Written as a classic thread-safe singleton (eager `static final` instance + `AtomicLong`) so it is explicit and can be used from `OrderBuilder`, which is not a Spring bean. | FR-8, NFR-9 |
| 4 | **Decorator** | Structural | `domain.order.addon`: `OrderItemComponent` (component), `BaseOrderItem` (concrete component), `AddOnDecorator` (abstract decorator), `ExtraCheeseDecorator`, `ExtraSauceDecorator`, `LargeSizeDecorator` | Add-ons can be combined freely (cheese + sauce + large). Subclassing every combination would cause a class explosion (2³ = 8 classes per item). Each decorator adds its own price and label, and they can be stacked at runtime. | FR-7 |
| 5 | **Facade** | Structural | `service.OrderService` | One use case such as "place order" involves repositories, decorators, a strategy, the builder, the generator and the publisher. The facade gives controllers one simple method per use case and hides that complexity. Controllers stay thin, and the orchestration can be unit tested with Mockito. | All order FRs |
| 6 | **State** | Behavioural | `domain.order.state`: `OrderState` interface; `PlacedState`, `PreparingState`, `ReadyState`, `ServedState`, `CancelledState`; `OrderStates` lookup; context = `Order` | Which actions are legal depends on the current status. Without State, every method in `Order` would need a `switch(status)`. With it, each state class holds only its own rules. Default interface methods reject a transition unless a state overrides it, so illegal transitions are rejected by default. | FR-12–FR-14 |
| 7 | **Strategy** | Behavioural | `domain.pricing`: `PricingStrategy` interface; `StandardPricing`, `HappyHourPricing`, `LoyaltyPricing`, `BulkOrderPricing`; `PricingStrategyResolver` | The discount algorithm is chosen per order at runtime, and the algorithms differ (happy hour looks only at drinks, bulk has a threshold). Each algorithm lives in its own class, so a new promotion means one new class and no `if/else` chain in the service (Open/Closed Principle). | FR-9 |
| 8 | **Observer** | Behavioural | `domain.notification`: `OrderEventPublisher` (subject: `subscribe`/`unsubscribe`/`publish`), `OrderStatusListener` (observer), `KitchenDisplayListener`, `CustomerNotificationListener`, `AuditLogListener`; event = `OrderStatusChangedEvent` | Several independent parts must react to a status change, and more may be added later (e.g. SMS). The service publishes one event without knowing who listens. The subject and observers are written by hand, not with Spring `ApplicationEvent`, so the pattern is visible. Spring only injects the listener list at start-up. | FR-15, FR-16, NFR-8 |
| 9 | **Repository** | Enterprise (Fowler, *PoEAA*) | Interfaces `domain.repository.OrderRepository`, `MenuItemRepository`; implementations `persistence.JpaOrderRepository`, `JpaMenuItemRepository` (delegate to Spring Data) | Services work with collection-like interfaces defined *by the domain* (`save`, `findById`, `findByStatus`) and do not know about JPA. This keeps persistence swappable, which matters for Part 2. It also makes `OrderService` easy to unit test, because we mock our own small interface instead of Spring's large `JpaRepository`. | FR-11, NFR-4 |

## How the patterns work together

```
OrderController ─▶ OrderService «Facade»
                     ├─ MenuItemRepository «Repository» ─▶ MenuItem (created by MenuItemFactory «Factory»)
                     ├─ AddOn.decorate() ─▶ ExtraCheeseDecorator … «Decorator»
                     ├─ PricingStrategyResolver ─▶ PricingStrategy «Strategy»
                     ├─ OrderBuilder «Builder» ─▶ OrderNumberGenerator «Singleton»
                     ├─ Order ─▶ OrderState «State»
                     ├─ OrderRepository «Repository»
                     └─ OrderEventPublisher «Observer subject» ─▶ listeners «Observers»
```

## Design decisions and alternatives considered

| Decision | Alternative | Why we chose this |
|---|---|---|
| State objects are **stateless** and shared; `Order` stores only the `OrderStatus` enum (persisted), and `OrderStates.of(status)` returns the matching state object. | Store the state object in the entity. | JPA can persist an enum column directly. A state object would need a converter. The enum is the persisted form, and the State classes hold the behaviour. |
| Each state method **returns the next `OrderStatus`**, and `Order` applies it in its private `moveTo()`. *(Changed during Step 2: the design first had the state call a package-private `order.changeStatus()`.)* | The state calls a setter on `Order` (the GoF variant). | The state classes live in the sub-package `domain.order.state`, so a package-private setter would not be visible to them, and a public setter would let any code skip the rules. Returning the next status keeps `Order.status` fully private and makes each state a small pure function that is trivial to unit test. |
| Decorators are used at **order time**. The resulting description and unit price are **stored** in `OrderLine`, along with the add-on list. | Rebuild the decorator chain every time the order is read. | A price snapshot is correct for orders: a later menu price change must not change a past order's total. |
| `AddOn` enum constants each create their decorator (`EXTRA_CHEESE.decorate(c)`). | A separate `AddOnDecoratorFactory` with a `switch`. | The enum is the only place that knows the mapping, so a new add-on cannot be forgotten in a switch. This is not counted as an extra pattern. |
| Singleton via eager `private static final INSTANCE`. | `enum` singleton, or a Spring `@Component`. | The enum singleton is shorter, but the classic form shows the pattern more clearly (private constructor, static accessor). A Spring bean is a singleton only by container scope and would not count as "explicit". There is no `reset()` test hook: resetting a JVM-wide counter during a test run could hand out a number that already exists in the database, so tests check "the next number is one higher" instead. |
| Observer listeners are injected as `List<OrderStatusListener>` and subscribed in the publisher's constructor. `subscribe`/`unsubscribe` stay public. | Spring `@EventListener`. | We keep the explicit Subject/Observer API (required by the brief) and still let Spring wire the concrete listeners. Unit tests can subscribe mock listeners by hand. |
| `PricingStrategyResolver` picks the strategy from an `EnumMap`. | A `switch` inside `OrderService`. | The resolver is filled from all `PricingStrategy` beans (`type()` → strategy), so adding a strategy needs no change in the resolver. |

## Patterns deliberately *not* used

- **Abstract Factory** — there is only one product family (menu items). It would add classes
  without benefit.
- **Command** for status actions — this would be a reasonable alternative to one endpoint per
  transition, but State already holds the rules. Command would only add undo/queueing, which is
  not required.
