# State Diagram — Order Lifecycle

Implements FR-12 – FR-14. Each state below is a class implementing `OrderState`
(see [class-diagram.md §4](class-diagram.md#4-state--order-lifecycle)).

```mermaid
stateDiagram-v2
    [*] --> PLACED : placeOrder()

    PLACED --> PREPARING : startPreparing()
    PLACED --> CANCELLED : cancel()

    PREPARING --> READY : markReady()
    PREPARING --> CANCELLED : cancel()

    READY --> SERVED : serve()

    SERVED --> [*]
    CANCELLED --> [*]

    note right of PLACED
        Kitchen display shows the order.
    end note
    note right of READY
        Customer is notified "order ready".
        Can no longer be cancelled.
    end note
```

## Transition table

Rows are the current state, columns the requested action. ✅ = allowed (shows the new state),
❌ = rejected with `InvalidStateTransitionException` → HTTP 409, order unchanged.

| Current \ Action | `startPreparing` | `markReady` | `serve` | `cancel` |
|---|---|---|---|---|
| **PLACED** | ✅ PREPARING | ❌ | ❌ | ✅ CANCELLED |
| **PREPARING** | ❌ | ✅ READY | ❌ | ✅ CANCELLED |
| **READY** | ❌ | ❌ | ✅ SERVED | ❌ |
| **SERVED** (final) | ❌ | ❌ | ❌ | ❌ |
| **CANCELLED** (final) | ❌ | ❌ | ❌ | ❌ |

This table is also the plan for the unit tests of the State pattern: 20 cells → one
parameterised JUnit test covering every combination.
