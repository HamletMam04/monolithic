# Use-Case Diagram

Mermaid has no native UML use-case diagram type, so it is drawn as a flowchart using UML
conventions:

- **Actors** are drawn as person-labelled boxes outside the system boundary.
- **Use cases** are drawn as rounded (stadium) shapes inside the boundary.
- The **subgraph** is the system boundary.
- Solid lines = actor participates; dashed lines labelled `«include»` = one use case always
  uses another; dotted lines to the Customer = it receives notifications (secondary actor).

```mermaid
flowchart LR
    Manager["👤 Manager"]
    Waiter["👤 Waiter"]
    Kitchen["👤 Kitchen Staff"]
    Customer["👤 Customer<br/>(secondary)"]

    subgraph System["Restaurant Order Manager"]
        direction TB
        UC1(["UC-1 Add menu item"])
        UC2(["UC-2 Change item availability"])
        UC3(["UC-3 Browse menu"])
        UC4(["UC-4 Place order"])
        UC4a(["Customise item with add-ons"])
        UC4b(["Apply pricing strategy"])
        UC5(["UC-5 Advance order in kitchen"])
        UC6(["UC-6 Serve order"])
        UC7(["UC-7 Cancel order"])
        UC8(["UC-8 View orders & notifications"])
        N(["Notify status change"])
    end

    Manager --- UC1
    Manager --- UC2
    Manager --- UC8

    Waiter --- UC3
    Waiter --- UC4
    Waiter --- UC6
    Waiter --- UC7
    Waiter --- UC8

    Kitchen --- UC5

    UC4 -.->|«include»| UC4a
    UC4 -.->|«include»| UC4b
    UC4 -.->|«include»| N
    UC5 -.->|«include»| N
    UC6 -.->|«include»| N
    UC7 -.->|«include»| N

    N -.-> Customer
    N -.-> Kitchen
```
