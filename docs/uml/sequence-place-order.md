# Sequence Diagram — Place Order (UC-4), final (refactored) code

Scenario: a waiter orders **1 × Burger with extra cheese** for table 5 using `STANDARD` pricing.
The `alt` blocks show the main alternative flows from [use-cases.md](../use-cases.md#uc-4-place-order).

```mermaid
sequenceDiagram
    autonumber
    actor W as Waiter
    participant C as OrderController
    participant S as OrderService<br/>«Facade»
    participant MR as MenuItemRepository<br/>«Repository»
    participant MI as MenuItem
    participant AO as AddOn decorators<br/>«Decorator»
    participant PR as PricingStrategyResolver
    participant PS as PricingStrategy<br/>«Strategy»
    participant B as OrderBuilder<br/>«Builder»
    participant NG as OrderNumberGenerator<br/>«Singleton»
    participant OR as OrderRepository<br/>«Repository»
    participant AC as AfterCommitEventPublisher
    participant P as OrderEventPublisher<br/>«Subject»
    participant L as Listeners<br/>«Observers»

    W->>C: POST /api/orders {table 5, lines, STANDARD}
    C->>C: @Valid CreateOrderRequest
    alt request invalid (no lines, bad table, qty < 1)
        C-->>W: 400 Bad Request
    end
    C->>S: placeOrder(request.toCommand())
    activate S
    Note over S: @Transactional begins

    S->>PR: resolve(STANDARD)
    PR-->>S: StandardPricing
    S->>B: new OrderBuilder().table(5).customer(...).pricing(strategy)

    loop for each line
        S->>MR: findById(menuItemId)
        alt not found
            MR-->>S: Optional.empty
            S-->>C: throw MenuItemNotFoundException
            C-->>W: 404 Not Found
        end
        MR-->>S: MenuItem (Burger)
        S->>MI: toOrderItem([EXTRA_CHEESE])
        alt unavailable or add-on not allowed
            MI-->>S: throw InvalidOrderException
            S-->>C: (propagates)
            C-->>W: 400 Bad Request
        end
        MI->>AO: EXTRA_CHEESE.decorate(new BaseOrderItem(burger))
        AO-->>MI: ExtraCheeseDecorator (unitPrice 10.50)
        MI-->>S: OrderItemComponent
        S->>B: line(component, 1)
    end

    S->>B: build()
    activate B
    B->>B: validate (table 1-50, >= 1 line)
    B->>PS: calculate(lines)
    PS-->>B: PricingResult(10.50, 0.00, 10.50)
    B->>NG: getInstance().next()
    NG-->>B: "ORD-0001"
    B-->>S: Order (status PLACED)
    deactivate B

    S->>OR: save(order)
    OR-->>S: Order (id = 1)

    S->>AC: publish(OrderStatusChangedEvent(1, null → PLACED))
    AC->>AC: register afterCommit() callback
    Note over S: method returns → Spring's @Transactional proxy commits
    AC->>P: afterCommit(): publish(event)
    P->>L: onStatusChanged(event) (kitchen, customer, audit)
    S-->>C: Order
    deactivate S
    C->>C: OrderResponse.from(order)
    C-->>W: 201 Created + Location + OrderResponse JSON
```

**Design note: event timing (refactoring R1).** In v1, step "publish" called the listeners
directly, *inside* the transaction, so a failed commit could leave notifications that described
a change that never happened. Now `AfterCommitEventPublisher` registers a callback, and Spring
runs it only after a successful commit. On rollback the event is discarded. The callback runs on
the same thread before the HTTP response is written, so the notifications already exist when the
client receives `201`.
