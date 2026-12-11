# Use Cases — Restaurant Order Manager

Actors are defined in [context-requirements.md](context-requirements.md#3-stakeholders-and-users).
The use-case diagram is in [uml/use-case-diagram.md](uml/use-case-diagram.md).

| ID | Name | Primary actor | Requirements |
|---|---|---|---|
| UC-1 | Add menu item | Manager | FR-1, FR-2 |
| UC-2 | Change menu item availability | Manager | FR-4 |
| UC-3 | Browse menu | Waiter | FR-3 |
| UC-4 | Place order (with add-ons and pricing) | Waiter | FR-6 – FR-10, FR-12, FR-15 |
| UC-5 | Advance order in kitchen (start preparing / mark ready) | Kitchen Staff | FR-13, FR-14, FR-15 |
| UC-6 | Serve order | Waiter | FR-13, FR-14, FR-15 |
| UC-7 | Cancel order | Waiter | FR-13, FR-14, FR-15 |
| UC-8 | View orders and notifications | Manager, Waiter | FR-11, FR-16 |

---

## UC-1 Add menu item

- **Primary actor:** Manager
- **Preconditions:** none.
- **Postconditions (success):** a new available menu item of the right kind exists.
- **Main flow:**
  1. Manager sends name, category and base price (`POST /api/menu`).
  2. System validates the input (name not blank, price > 0, known category).
  3. System asks the **MenuItemFactory** to create the item for the category
     (`MainDish`, `Drink` or `Dessert`, each with its allowed add-ons).
  4. System saves the item and returns it with its id (HTTP 201).
- **Alternative flows:**
  - **2a. Invalid input** (blank name, price ≤ 0): system returns HTTP 400 with the reason; nothing is saved.
  - **2b. Unknown category:** system returns HTTP 400.

## UC-2 Change menu item availability

- **Primary actor:** Manager
- **Preconditions:** the menu item exists.
- **Postconditions:** the item's `available` flag has the requested value.
- **Main flow:**
  1. Manager sends `PATCH /api/menu/{id}/availability` with `available: true|false`.
  2. System loads the item, updates the flag and saves it.
  3. System returns the updated item (HTTP 200).
- **Alternative flows:**
  - **2a. Item not found:** HTTP 404.

## UC-3 Browse menu

- **Primary actor:** Waiter
- **Preconditions:** none.
- **Main flow:**
  1. Waiter requests `GET /api/menu?availableOnly=true`.
  2. System returns the list of items with id, name, category, base price and allowed add-ons.
- **Alternative flows:**
  - **1a. `availableOnly` omitted:** system returns all items, including unavailable ones.
  - **2a. Menu is empty:** system returns an empty list (HTTP 200).

## UC-4 Place order

- **Primary actor:** Waiter
- **Secondary actors:** Kitchen Staff, Customer (receive notifications)
- **Preconditions:** the menu contains at least one available item.
- **Postconditions (success):** an order in status `PLACED` is saved with a unique order number,
  correct prices, and listeners have been notified.
- **Main flow:**
  1. Waiter sends `POST /api/orders` with table number, optional customer name, pricing type
     and a list of lines (menu item id, quantity, add-ons).
  2. System validates the request shape (table 1–50, ≥ 1 line, quantity ≥ 1).
  3. For each line, system loads the menu item and checks it is available.
  4. For each line, system wraps the item in add-on **decorators** to compute the line's
     description and unit price.
  5. System selects the **pricing strategy** for the pricing type.
  6. System uses the **OrderBuilder** to assemble the order; the order number comes from the
     **OrderNumberGenerator** singleton; status is `PLACED`.
  7. Strategy calculates subtotal, discount and total.
  8. System saves the order through the **OrderRepository**.
  9. System publishes an "order placed" event; kitchen display, customer notifier and audit log
     **observers** react.
  10. System returns the order (HTTP 201).
- **Alternative flows:**
  - **2a. No lines / invalid table / quantity < 1:** HTTP 400; nothing saved, no notification.
  - **3a. Menu item not found:** HTTP 404 naming the missing id.
  - **3b. Menu item unavailable:** HTTP 400 ("item X is not available").
  - **4a. Add-on not allowed for the item** (e.g. `EXTRA_CHEESE` on a drink): HTTP 400.
  - **5a. Pricing type omitted:** `STANDARD` is used.
  - **7a. `BULK` chosen but subtotal < 100.00:** discount is 0; order is still placed.

## UC-5 Advance order in kitchen

- **Primary actor:** Kitchen Staff
- **Preconditions:** the order exists.
- **Postconditions (success):** the order moved one step forward; listeners notified.
- **Main flow:**
  1. Kitchen staff sends `POST /api/orders/{id}/start-preparing`.
  2. System loads the order and delegates to its current **state** object.
  3. State `PLACED` allows the transition; order becomes `PREPARING`.
  4. System saves the order and publishes a status-changed event.
  5. Later, kitchen staff sends `POST /api/orders/{id}/mark-ready`; steps 2–4 repeat with
     `PREPARING → READY`. The customer notifier records "Your order is ready".
- **Alternative flows:**
  - **2a. Order not found:** HTTP 404.
  - **3a. Transition not allowed from the current state** (e.g. `mark-ready` on a `PLACED`
    order): HTTP 409; order unchanged; no notification.

## UC-6 Serve order

- **Primary actor:** Waiter
- **Preconditions:** the order exists and is `READY`.
- **Postconditions:** order is `SERVED` (a final state); listeners notified.
- **Main flow:**
  1. Waiter sends `POST /api/orders/{id}/serve`.
  2. System delegates to the current state; `READY → SERVED`.
  3. System saves and publishes the event; returns the order.
- **Alternative flows:**
  - **2a. Order not `READY`:** HTTP 409; order unchanged.

## UC-7 Cancel order

- **Primary actor:** Waiter
- **Preconditions:** the order exists.
- **Postconditions:** order is `CANCELLED` (a final state); listeners notified.
- **Main flow:**
  1. Waiter sends `POST /api/orders/{id}/cancel`.
  2. System delegates to the current state; `PLACED` or `PREPARING` → `CANCELLED`.
  3. System saves, publishes the event (kitchen display drops the order), returns the order.
- **Alternative flows:**
  - **2a. Order already `READY`, `SERVED` or `CANCELLED`:** HTTP 409 — food that is already
    cooked or served cannot be cancelled in this system.

## UC-8 View orders and notifications

- **Primary actors:** Manager, Waiter
- **Preconditions:** none.
- **Main flow:**
  1. Actor requests `GET /api/orders?status=READY` (status optional).
  2. System returns the matching orders, newest first.
  3. Actor requests `GET /api/orders/{id}` for detail, including lines, add-ons and prices.
  4. Actor requests `GET /api/orders/{id}/notifications` to see the notifications sent.
- **Alternative flows:**
  - **1a. Unknown status value:** HTTP 400.
  - **3a / 4a. Order not found:** HTTP 404.
