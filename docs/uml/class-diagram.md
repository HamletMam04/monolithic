# Class Diagrams

One diagram with every class would be unreadable, so the model is shown as an **overview**
followed by **one diagram per pattern area**. Fields and methods are the planned public surface;
small helpers may be added during implementation.

Notation: `<|--` inheritance, `<|..` implements, `*--` composition, `o--` aggregation,
`-->` association, `..>` dependency.

## 1. Overview (layers and main collaborators)

```mermaid
classDiagram
    direction LR

    class OrderController {
        +placeOrder(CreateOrderRequest) ResponseEntity
        +getOrder(Long) OrderResponse
        +listOrders(OrderStatus) List~OrderResponse~
        +startPreparing(Long) OrderResponse
        +markReady(Long) OrderResponse
        +serve(Long) OrderResponse
        +cancel(Long) OrderResponse
        +notifications(Long) List~NotificationResponse~
    }
    class MenuController {
        +list(boolean) List~MenuItemResponse~
        +create(CreateMenuItemRequest) ResponseEntity
        +setAvailability(Long, boolean) MenuItemResponse
    }
    class OrderService {
        <<Facade>>
        +placeOrder(PlaceOrderCommand) Order
        +getOrder(Long) Order
        +listOrders(OrderStatus) List~Order~
        +startPreparing(Long) Order
        +markReady(Long) Order
        +serve(Long) Order
        +cancel(Long) Order
        +notificationsFor(Long) List~String~
    }
    class MenuService {
        +listMenu(boolean) List~MenuItem~
        +addMenuItem(MenuCategory, String, BigDecimal) MenuItem
        +setAvailability(Long, boolean) MenuItem
    }
    class OrderRepository {
        <<Repository>>
    }
    class MenuItemRepository {
        <<Repository>>
    }
    class MenuItemFactory {
        <<Factory>>
    }
    class OrderBuilder {
        <<Builder>>
    }
    class PricingStrategyResolver
    class AfterCommitEventPublisher
    class OrderEventPublisher {
        <<Subject>>
    }
    class Order
    class MenuItem

    OrderController --> OrderService
    MenuController --> MenuService
    OrderService --> OrderRepository
    OrderService --> MenuItemRepository
    OrderService --> PricingStrategyResolver
    OrderService --> AfterCommitEventPublisher
    AfterCommitEventPublisher --> OrderEventPublisher : after commit
    OrderService ..> OrderBuilder : creates
    MenuService --> MenuItemRepository
    MenuService --> MenuItemFactory
    OrderBuilder ..> Order : builds
    MenuItemFactory ..> MenuItem : creates
    OrderRepository ..> Order
    MenuItemRepository ..> MenuItem
```

## 2. Domain core: Order aggregate, Builder, Singleton

```mermaid
classDiagram
    class Order {
        -Long id
        -String orderNumber
        -int tableNumber
        -String customerName
        -OrderStatus status
        -PricingType pricingType
        -BigDecimal subtotal
        -BigDecimal discount
        -BigDecimal total
        -Instant createdAt
        -List~OrderLine~ lines
        +startPreparing() void
        +markReady() void
        +serve() void
        +cancel() void
        +getStatus() OrderStatus
        -currentState() OrderState
        -moveTo(OrderStatus) void
    }
    class OrderLine {
        -Long id
        -Long menuItemId
        -String description
        -MenuCategory category
        -int quantity
        -Set~AddOn~ addOns
        -BigDecimal unitPrice
        +lineTotal() BigDecimal
    }
    class OrderBuilder {
        <<Builder>>
        -Integer tableNumber
        -String customerName
        -List~OrderLine~ lines
        -PricingStrategy pricingStrategy
        +table(int) OrderBuilder
        +customer(String) OrderBuilder
        +line(OrderItemComponent, int) OrderBuilder
        +pricing(PricingStrategy) OrderBuilder
        +build() Order
    }
    class OrderNumberGenerator {
        <<Singleton>>
        -OrderNumberGenerator INSTANCE$
        -AtomicLong counter
        -OrderNumberGenerator()
        +getInstance()$ OrderNumberGenerator
        +next() String
    }
    class OrderStatus {
        <<enumeration>>
        PLACED
        PREPARING
        READY
        SERVED
        CANCELLED
    }

    Order "1" *-- "1..*" OrderLine : lines
    Order --> OrderStatus
    OrderBuilder ..> Order : builds
    OrderBuilder ..> OrderLine : creates
    OrderBuilder ..> OrderNumberGenerator : next()
```

## 3. Factory Method — menu items

```mermaid
classDiagram
    class MenuItem {
        <<abstract>>
        -Long id
        -String name
        -BigDecimal basePrice
        -boolean available
        +getCategory()* MenuCategory
        +allowedAddOns()* Set~AddOn~
        +allows(AddOn) boolean
        +toOrderItem(Collection~AddOn~) OrderItemComponent
        +setAvailable(boolean) void
    }
    class MainDish {
        +getCategory() MenuCategory
        +allowedAddOns() Set~AddOn~
    }
    class Drink {
        +getCategory() MenuCategory
        +allowedAddOns() Set~AddOn~
    }
    class Dessert {
        +getCategory() MenuCategory
        +allowedAddOns() Set~AddOn~
    }
    class MenuCategory {
        <<enumeration>>
        MAIN
        DRINK
        DESSERT
    }
    class MenuItemFactory {
        <<Factory>>
        +create(MenuCategory, String, BigDecimal) MenuItem
    }

    MenuItem <|-- MainDish
    MenuItem <|-- Drink
    MenuItem <|-- Dessert
    MenuItem --> MenuCategory
    MenuItemFactory ..> MainDish : creates
    MenuItemFactory ..> Drink : creates
    MenuItemFactory ..> Dessert : creates
```

Allowed add-ons: `MainDish` → cheese, sauce, large; `Drink` → large; `Dessert` → sauce, large.

## 4. State — order lifecycle

```mermaid
classDiagram
    class Order {
        -OrderStatus status
        +startPreparing() void
        +markReady() void
        +serve() void
        +cancel() void
        -moveTo(OrderStatus) void
    }
    class OrderState {
        <<interface>>
        +status() OrderStatus
        +startPreparing() OrderStatus
        +markReady() OrderStatus
        +serve() OrderStatus
        +cancel() OrderStatus
    }
    class PlacedState
    class PreparingState
    class ReadyState
    class ServedState
    class CancelledState
    class OrderStates {
        +of(OrderStatus)$ OrderState
    }

    OrderState <|.. PlacedState
    OrderState <|.. PreparingState
    OrderState <|.. ReadyState
    OrderState <|.. ServedState
    OrderState <|.. CancelledState
    Order ..> OrderStates : currentState()
    OrderStates --> OrderState
```

`OrderState` provides **default methods** that throw `InvalidStateTransitionException`; each
concrete state overrides only the transitions it allows (e.g. `PlacedState` overrides
`startPreparing` and `cancel`). Each allowed action **returns the next status**, and `Order`
applies it in its private `moveTo()`. Example: `order.serve()` →
`OrderStates.of(status).serve()` → `ReadyState` returns `SERVED` → `moveTo(SERVED)`.

## 5. Decorator — add-ons

```mermaid
classDiagram
    class OrderItemComponent {
        <<interface>>
        +description() String
        +unitPrice() BigDecimal
        +menuItem() MenuItem
    }
    class BaseOrderItem {
        -MenuItem menuItem
        +description() String
        +unitPrice() BigDecimal
    }
    class AddOnDecorator {
        <<abstract>>
        #OrderItemComponent wrapped
        +description() String
        +unitPrice() BigDecimal
        #extraPrice()* BigDecimal
        #label()* String
    }
    class ExtraCheeseDecorator
    class ExtraSauceDecorator
    class LargeSizeDecorator
    class AddOn {
        <<enumeration>>
        EXTRA_CHEESE
        EXTRA_SAUCE
        LARGE_SIZE
        +decorate(OrderItemComponent) OrderItemComponent
    }

    OrderItemComponent <|.. BaseOrderItem
    OrderItemComponent <|.. AddOnDecorator
    AddOnDecorator o-- OrderItemComponent : wraps
    AddOnDecorator <|-- ExtraCheeseDecorator
    AddOnDecorator <|-- ExtraSauceDecorator
    AddOnDecorator <|-- LargeSizeDecorator
    AddOn ..> AddOnDecorator : creates
```

Prices: cheese +1.50, sauce +0.75, large +2.00. Example: Burger (9.00) + cheese + large →
`new LargeSizeDecorator(new ExtraCheeseDecorator(new BaseOrderItem(burger)))` →
description `"Burger + extra cheese + large"`, unit price `12.50`.

## 6. Strategy (+ Template Method) — pricing

```mermaid
classDiagram
    class PricingStrategy {
        <<interface>>
        +type() PricingType
        +calculate(List~OrderLine~) PricingResult
    }
    class PricingResult {
        <<record>>
        BigDecimal subtotal
        BigDecimal discount
        BigDecimal total
    }
    class StandardPricing
    class PercentageDiscountPricing {
        <<abstract>>
        +calculate(List~OrderLine~) PricingResult
        #rate()* BigDecimal
        #discountableAmount(List~OrderLine~, BigDecimal)* BigDecimal
    }
    class HappyHourPricing {
        #rate() BigDecimal
        #discountableAmount() BigDecimal
    }
    class LoyaltyPricing {
        #rate() BigDecimal
        #discountableAmount() BigDecimal
    }
    class BulkOrderPricing {
        #rate() BigDecimal
        #discountableAmount() BigDecimal
    }
    class PricingStrategyResolver {
        -EnumMap strategies
        +resolve(PricingType) PricingStrategy
    }
    class PricingType {
        <<enumeration>>
        STANDARD
        HAPPY_HOUR
        LOYALTY
        BULK
    }

    PricingStrategy <|.. StandardPricing
    PricingStrategy <|.. PercentageDiscountPricing
    PercentageDiscountPricing <|-- HappyHourPricing
    PercentageDiscountPricing <|-- LoyaltyPricing
    PercentageDiscountPricing <|-- BulkOrderPricing
    PricingStrategy ..> PricingResult
    PricingStrategyResolver o-- PricingStrategy
```

**Template Method (added in refactoring R3):** `PercentageDiscountPricing.calculate()` is
`final` and fixes the algorithm: subtotal, then discountable amount × `rate()`, rounded via
`Money`. The three discount strategies override only `rate()` and `discountableAmount()`.
`StandardPricing` has no discount, so it implements `PricingStrategy` directly.

## 7. Observer — status notifications

```mermaid
classDiagram
    class OrderEventPublisher {
        <<Subject>>
        -List~OrderStatusListener~ listeners
        +subscribe(OrderStatusListener) void
        +unsubscribe(OrderStatusListener) void
        +publish(OrderStatusChangedEvent) void
        +listeners() List~OrderStatusListener~
    }
    class OrderStatusListener {
        <<interface>>
        +onStatusChanged(OrderStatusChangedEvent) void
    }
    class OrderStatusChangedEvent {
        <<record>>
        Long orderId
        String orderNumber
        int tableNumber
        OrderStatus from
        OrderStatus to
        Instant occurredAt
    }
    class KitchenDisplayListener {
        -Set~String~ activeOrders
        +activeOrders() Set~String~
    }
    class CustomerNotificationListener
    class AuditLogListener
    class NotificationLog {
        -Map messagesByOrderId
        +add(Long, String) void
        +forOrder(Long) List~String~
    }

    class AfterCommitEventPublisher {
        +publish(OrderStatusChangedEvent) void
    }
    AfterCommitEventPublisher --> OrderEventPublisher : publish() in afterCommit()
    OrderEventPublisher o-- "0..*" OrderStatusListener
    OrderStatusListener <|.. KitchenDisplayListener
    OrderStatusListener <|.. CustomerNotificationListener
    OrderStatusListener <|.. AuditLogListener
    OrderEventPublisher ..> OrderStatusChangedEvent
    CustomerNotificationListener --> NotificationLog
```

## 8. Repository

```mermaid
classDiagram
    class OrderRepository {
        <<interface>>
        +save(Order) Order
        +findById(Long) Optional~Order~
        +findAll() List~Order~
        +findByStatus(OrderStatus) List~Order~
    }
    class MenuItemRepository {
        <<interface>>
        +save(MenuItem) MenuItem
        +findById(Long) Optional~MenuItem~
        +findAll() List~MenuItem~
        +findAvailable() List~MenuItem~
    }
    class JpaOrderRepository {
        -SpringDataOrderJpaRepository jpa
    }
    class JpaMenuItemRepository {
        -SpringDataMenuItemJpaRepository jpa
    }
    class SpringDataOrderJpaRepository {
        <<interface>>
    }
    class SpringDataMenuItemJpaRepository {
        <<interface>>
    }
    class JpaRepository {
        <<interface>>
    }

    OrderRepository <|.. JpaOrderRepository
    MenuItemRepository <|.. JpaMenuItemRepository
    JpaOrderRepository --> SpringDataOrderJpaRepository
    JpaMenuItemRepository --> SpringDataMenuItemJpaRepository
    JpaRepository <|-- SpringDataOrderJpaRepository
    JpaRepository <|-- SpringDataMenuItemJpaRepository
```
