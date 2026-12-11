# Sequence Diagram — Place Order (UC-4)

Scenario: a waiter orders **1 × Burger with extra cheese** for table 5 using `STANDARD` pricing.
The `alt` blocks show the main alternative flows from [use-cases.md](../use-cases.md#uc-4-place-order).

```mermaid
sequenceDiagram
    autonumber
    actor W as Waiter
    participant C as OrderController
    participant S as OrderService<br/>«Facade»
    participant MR as MenuItemRepository<br/>«Repository»
    participant AO as AddOn / Decorators<br/>«Decorator»
    participant PR as PricingStrategyResolver
    participant PS as PricingStrategy<br/>«Strategy»
    participant B as OrderBuilder<br/>«Builder»
    participant NG as OrderNumberGenerator<br/>«Singleton»
    participant OR as OrderRepository<br/>«Repository»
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

    loop for each line
        S->>MR: findById(menuItemId)
        alt not found
            MR-->>S: Optional.empty
            S-->>C: throw MenuItemNotFoundException
            C-->>W: 404 Not Found
        end
        MR-->>S: MenuItem (Burger)
        S->>S: check available / allows(addOn)
        alt unavailable or add-on not allowed
            S-->>C: throw InvalidOrderException
            C-->>W: 400 Bad Request
        end
        S->>AO: EXTRA_CHEESE.decorate(new BaseOrderItem(burger))
        AO-->>S: ExtraCheeseDecorator (unitPrice 10.50)
    end

    S->>PR: resolve(STANDARD)
    PR-->>S: StandardPricing

    S->>B: new OrderBuilder().table(5).line(component, 1).pricing(strategy)
    S->>B: build()
    activate B
    B->>B: validate (>= 1 line, table set)
    B->>NG: getInstance().next()
    NG-->>B: "ORD-0001"
    B->>PS: calculate(lines)
    PS-->>B: PricingResult(10.50, 0.00, 10.50)
    B-->>S: Order (status PLACED)
    deactivate B

    S->>OR: save(order)
    OR-->>S: Order (id = 1)

    S->>P: publish(OrderStatusChangedEvent(1, null → PLACED))
    P->>L: onStatusChanged(event) (kitchen, customer, audit)
    L-->>P: done
    Note over S: @Transactional commits
    S-->>C: Order
    deactivate S
    C->>C: map to OrderResponse
    C-->>W: 201 Created + OrderResponse JSON
```

**Design note — event timing.** In v1 the event is published inside the transaction, just
before commit. If saving failed afterwards, listeners would already have reacted. Because all
listeners are in-memory and the save happens *before* publish, this is acceptable for v1; a
possible refactoring is to publish only after commit (e.g. `TransactionSynchronization`).
This is noted as a candidate for the refactoring step.
