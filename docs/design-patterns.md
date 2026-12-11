# Design Patterns — Justification

The project uses **10 design patterns**, all as explicit classes or interfaces in project code
(not only Spring's implicit behaviour). Nine were planned in the design. The tenth, **Template
Method**, was introduced during refactoring to remove duplication between the discount
strategies (see [refactoring.md, R3](refactoring.md#r3-template-method-for-the-discount-strategies)).

Paths below are relative to `src/main/java/com/restaurant/ordermanager/`. UML for each pattern:
[uml/class-diagram.md](uml/class-diagram.md). Every class that plays a role in a pattern says
so in its Javadoc (search the code for "Design pattern:").

## Summary table

| # | Pattern | Category | Where in the code | Why it fits | Tests | Req. |
|---|---|---|---|---|---|---|
| 1 | **Builder** | Creational | [`domain/order/OrderBuilder.java`](../src/main/java/com/restaurant/ordermanager/domain/order/OrderBuilder.java) builds [`Order`](../src/main/java/com/restaurant/ordermanager/domain/order/Order.java) (package-private constructor). Used in `OrderService.placeOrder()`. | An order has required parts (table, ≥ 1 line), optional parts (customer, pricing) and derived parts (number, totals, status). A fluent builder avoids a long constructor, and `build()` checks every rule once, so an invalid `Order` can never exist. | `OrderBuilderTest` | FR-6, FR-8, FR-10 |
| 2 | **Factory Method** | Creational | [`domain/menu/MenuItemFactory.java`](../src/main/java/com/restaurant/ordermanager/domain/menu/MenuItemFactory.java) → `MainDish`, `Drink`, `Dessert` (subclasses of abstract [`MenuItem`](../src/main/java/com/restaurant/ordermanager/domain/menu/MenuItem.java); package-private constructors). Used by `MenuService` and `SampleMenuLoader`. | The category decides which subclass is created and so which add-ons are allowed. Callers ask for "a DRINK called Cola" without knowing the concrete class. A new category means one subclass and one `case`; callers don't change. | `MenuItemFactoryTest` | FR-1, FR-2, FR-5 |
| 3 | **Singleton** | Creational | [`domain/order/OrderNumberGenerator.java`](../src/main/java/com/restaurant/ordermanager/domain/order/OrderNumberGenerator.java): private constructor, `static getInstance()`, `AtomicLong`. Called from `OrderBuilder.build()`. | Order numbers must be unique across the whole application, so there must be exactly one counter. A classic thread-safe singleton makes this explicit and can be reached from `OrderBuilder`, which is not a Spring bean. | `OrderNumberGeneratorTest` (incl. 1000 numbers from 8 threads) | FR-8, NFR-9 |
| 4 | **Decorator** | Structural | [`domain/order/addon/`](../src/main/java/com/restaurant/ordermanager/domain/order/addon/): `OrderItemComponent` (component), `BaseOrderItem` (concrete component), `AddOnDecorator` (abstract decorator), `ExtraCheeseDecorator`, `ExtraSauceDecorator`, `LargeSizeDecorator`. The chain is built in `MenuItem.toOrderItem()`. | Add-ons combine freely (cheese + sauce + large). Subclassing every combination would need 2³ = 8 classes per item. Each decorator adds its own price and label, and they stack at runtime. | `AddOnDecoratorTest`, `MenuItemTest` | FR-7 |
| 5 | **Facade** | Structural | [`service/OrderService.java`](../src/main/java/com/restaurant/ordermanager/service/OrderService.java), called by `OrderController` | One use case such as "place order" involves repositories, decorators, a strategy, the builder, the generator, the State objects and the publisher. The facade gives controllers one method per use case and hides the rest, so controllers stay thin and the orchestration can be tested with Mockito. | `OrderServiceTest` | All order FRs |
| 6 | **State** | Behavioural | [`domain/order/state/`](../src/main/java/com/restaurant/ordermanager/domain/order/state/): `OrderState` interface; `PlacedState`, `PreparingState`, `ReadyState`, `ServedState`, `CancelledState`; `OrderStates` lookup. Context = `Order` (`startPreparing()`, `markReady()`, `serve()`, `cancel()`). | Which actions are legal depends on the current status. Without State, every method in `Order` would need a `switch(status)`. With it, each state class holds only its own rules, and default interface methods reject any transition a state doesn't explicitly allow. | `OrderStateTest` (all 20 cells), `OrderTest`, `order_lifecycle.feature` | FR-12–FR-14 |
| 7 | **Strategy** | Behavioural | [`domain/pricing/`](../src/main/java/com/restaurant/ordermanager/domain/pricing/): `PricingStrategy` interface; `StandardPricing`, `HappyHourPricing`, `LoyaltyPricing`, `BulkOrderPricing`; `PricingStrategyResolver` picks one per order. | The discount algorithm is chosen per order at runtime, and the algorithms differ (happy hour looks only at drinks, bulk has a threshold). A new promotion is one new class, with no `if/else` chain in the service (Open/Closed Principle). | `PricingStrategyTest`, `PricingStrategyResolverTest`, `pricing.feature` | FR-9 |
| 8 | **Observer** | Behavioural | [`domain/notification/`](../src/main/java/com/restaurant/ordermanager/domain/notification/): `OrderEventPublisher` (subject: `subscribe`/`unsubscribe`/`publish`), `OrderStatusListener` (observer), `KitchenDisplayListener`, `CustomerNotificationListener`, `AuditLogListener`; event = `OrderStatusChangedEvent`. Events are handed over after commit by `service/AfterCommitEventPublisher`. | Several independent parts must react to a status change, and more may come (e.g. SMS). The service publishes one event without knowing who listens. Subject and observers are hand-written, not Spring `ApplicationEvent`, so the pattern is visible. | `OrderEventPublisherTest`, `ConcreteListenersTest`, `AfterCommitEventPublisherTest` | FR-15, FR-16, NFR-8 |
| 9 | **Repository** | Enterprise (Fowler, *PoEAA*) | Interfaces [`domain/repository/OrderRepository.java`](../src/main/java/com/restaurant/ordermanager/domain/repository/OrderRepository.java), `MenuItemRepository.java`; implementations [`persistence/JpaOrderRepository.java`](../src/main/java/com/restaurant/ordermanager/persistence/JpaOrderRepository.java), `JpaMenuItemRepository.java` (delegate to Spring Data). | Services use collection-like interfaces defined *by the domain* and don't know about JPA. Persistence can be swapped, and `OrderService` is easy to unit test, because we mock our own small interface instead of Spring's large `JpaRepository`. | `JpaOrderRepositoryTest`, mocked in `OrderServiceTest` | FR-11, NFR-4 |
| 10 | **Template Method** *(added in refactoring)* | Behavioural | [`domain/pricing/PercentageDiscountPricing.java`](../src/main/java/com/restaurant/ordermanager/domain/pricing/PercentageDiscountPricing.java): the `final calculate()` fixes the algorithm; `HappyHourPricing`, `LoyaltyPricing` and `BulkOrderPricing` fill in `rate()` and `discountableAmount()`. | The three discount strategies repeated the same steps (subtotal → discountable amount × rate → round → result). The template holds the steps once; subclasses supply only what varies. It complements Strategy: callers still see only `PricingStrategy`. | `PricingStrategyTest` | FR-9 |

## How the patterns work together (placing an order)

```
OrderController ─▶ OrderService «Facade»
                     ├─ MenuItemRepository «Repository» ─▶ MenuItem (created by MenuItemFactory «Factory»)
                     │                                       └─ toOrderItem() ─▶ AddOn decorators «Decorator»
                     ├─ PricingStrategyResolver ─▶ PricingStrategy «Strategy»
                     │                               └─ PercentageDiscountPricing «Template Method»
                     ├─ OrderBuilder «Builder» ─▶ OrderNumberGenerator «Singleton»
                     ├─ Order ─▶ OrderState «State»           (status changes)
                     ├─ OrderRepository «Repository»
                     └─ AfterCommitEventPublisher ─▶ OrderEventPublisher «Subject» ─▶ listeners «Observers»
```

## Design decisions and alternatives considered

| Decision | Alternative | Why we chose this |
|---|---|---|
| State objects are **stateless** and shared; `Order` stores only the `OrderStatus` enum (persisted), and `OrderStates.of(status)` returns the matching state object. | Store the state object in the entity. | JPA can persist an enum column directly. A state object would need a converter. The enum is the persisted form, and the State classes hold the behaviour. |
| Each state method **returns the next `OrderStatus`**, and `Order` applies it in its private `moveTo()`. *(Changed during Step 2: the design first had the state call a package-private `order.changeStatus()`.)* | The state calls a setter on `Order` (the GoF variant). | The state classes live in the sub-package `domain.order.state`, so a package-private setter would not be visible to them, and a public setter would let any code skip the rules. Returning the next status keeps `Order.status` fully private and makes each state a small pure function that is trivial to unit test. |
| Decorators are used at **order time**. The resulting description and unit price are **stored** in `OrderLine`, along with the add-on list. | Rebuild the decorator chain every time the order is read. | A price snapshot is correct for orders: a later menu price change must not change a past order's total. |
| `AddOn` enum constants each create their decorator (`EXTRA_CHEESE.decorate(c)`). | A separate `AddOnDecoratorFactory` with a `switch`. | The enum is the only place that knows the mapping, so a new add-on cannot be forgotten in a switch. This is not counted as an extra pattern. |
| Add-ons are applied in **declaration order** (`EnumSet` in `PlaceOrderCommand.Line`). | Keep the order the client sent. | JSON gives no reliable order for a set. A fixed order makes descriptions predictable (bug found in Step 3). |
| Singleton via eager `private static final INSTANCE`. | `enum` singleton, or a Spring `@Component`. | The enum singleton is shorter, but the classic form shows the pattern more clearly (private constructor, static accessor). A Spring bean is a singleton only by container scope and would not count as "explicit". There is no `reset()` test hook: resetting a JVM-wide counter during a test run could hand out a number that already exists in the database, so tests check "the next number is one higher" instead. |
| Observer listeners are injected as `List<OrderStatusListener>` and subscribed in the publisher's constructor. `subscribe`/`unsubscribe` stay public. | Spring `@EventListener`. | We keep the explicit Subject/Observer API (required by the brief) and still let Spring wire the concrete listeners. Unit tests can subscribe mock listeners by hand. |
| After-commit timing lives in `AfterCommitEventPublisher` (service layer), not in the Observer subject. | Make `OrderEventPublisher` transaction-aware, or use `@TransactionalEventListener`. | Transactions are a service-layer concern. The subject stays a plain, framework-free Observer that can be tested without Spring. |
| `PricingStrategyResolver` picks the strategy from an `EnumMap`. | A `switch` inside `OrderService`. | The resolver is filled from all `PricingStrategy` beans (`type()` → strategy), so adding a strategy needs no change in the resolver. |
| `StandardPricing` implements `PricingStrategy` directly instead of extending the template. | Extend `PercentageDiscountPricing` with rate 0. | A "0 % discount" would be a fake use of the template; no discount is simpler stated directly. |

## Patterns deliberately *not* used

- **Abstract Factory**: there is only one product family (menu items). It would add classes
  without benefit.
- **Command** for status actions: a reasonable alternative to one endpoint per transition, but
  State already holds the rules. Command would only add undo/queueing, which is not required.
