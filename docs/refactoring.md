# Refactoring Summary

| | Tag | Link |
|---|---|---|
| Before | `v1-tested` (generated v1 + tests) | [tree/v1-tested](https://github.com/HamletMam04/monolithic/tree/v1-tested) |
| After | `v2-refactored` | [tree/v2-refactored](https://github.com/HamletMam04/monolithic/tree/v2-refactored) |
| Full diff | | [compare/v1-tested...v2-refactored](https://github.com/HamletMam04/monolithic/compare/v1-tested...v2-refactored) |

**Method.** The v1 code was reviewed for correctness, duplication, misplaced responsibilities
and performance. Each refactoring was made while keeping the existing test suite green: all
**157 tests from v1 still pass** with no change to what they check. The only test edits were
renamed types (`OrderEventPublisher` → `AfterCommitEventPublisher` in one mock, and
`IllegalArgumentException` → `InvalidMenuItemException`). **14 new tests** prove the
improvements, giving **171 tests in total**.

## Overview

| # | Refactoring | Kind | Main benefit |
|---|---|---|---|
| R1 | Publish notifications only after the transaction commits | Correctness | Customers and the kitchen are never told about changes that were rolled back |
| R2 | Keep the money rounding rule in one `Money` class | Remove duplication | One rounding rule instead of 3 copies in 2 classes, plus implicit rounding elsewhere |
| R3 | Template Method for the discount strategies | Remove duplication, new pattern | Each strategy shrinks to its rate and what it discounts |
| R4 | Specific `BusinessRuleException` instead of mapping every `IllegalArgumentException` to 400 | Error handling | Bugs are no longer reported as the client's mistake |
| R5 | Move "can this item be ordered with these add-ons?" from `OrderService` into `MenuItem` | Responsibility (Information Expert) | Thinner facade; the rule sits with the data it checks |
| R6 | Lazy collections + `@EntityGraph` fetch joins | Performance | Listing orders: **N + 1 → 1** SQL query |

---

## R1. Publish notifications after commit

**Before** (`OrderService`): the event was published *inside* the transaction:

```java
@Transactional
private Order changeStatus(Long id, Consumer<Order> action) {
    ...
    Order saved = orderRepository.save(order);   // UPDATE is only sent to the DB at commit
    eventPublisher.publish(event);               // listeners run NOW, before the commit
    return saved;
}   // <- commit happens here, and could still fail
```

**Problem.** JPA writes the `UPDATE` at commit time. If the commit failed (constraint, lock,
lost connection), the transaction rolled back. By then the customer had already received "Your
order is ready", the kitchen display had dropped the order, and the database still said `PREPARING`.

**After.** The new [`service/AfterCommitEventPublisher`](../src/main/java/com/restaurant/ordermanager/service/AfterCommitEventPublisher.java) registers
the event with Spring's `TransactionSynchronizationManager` and publishes it in `afterCommit()`:

```java
if (TransactionSynchronizationManager.isSynchronizationActive()) {
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override public void afterCommit() { publisher.publish(event); }
    });
} else {
    publisher.publish(event);    // no transaction: publish immediately
}
```

`OrderService` now depends on `AfterCommitEventPublisher` instead of `OrderEventPublisher`.
The Observer subject itself is unchanged and still knows nothing about transactions.

**Benefit.** Observers only ever hear about committed changes, so notifications and database
always agree. The transaction concern sits in the service layer, where transactions are managed.

**Evidence.** `AfterCommitEventPublisherTest` uses real Spring transactions: there is no event
before commit, the event arrives after commit, and it is dropped on rollback.

---

## R2. One money rule: `Money`

**Before.** `setScale(2, RoundingMode.HALF_UP)` was copied 3 times, in `MenuItemFactory` and
twice in `PricingResult`. The strategies multiplied by their rates and relied on
`PricingResult` to round later. `OrderLine.lineTotal()` and the subtotal sum did not round at
all. The rule existed, but nobody owned it.

**After.** [`domain/Money.java`](../src/main/java/com/restaurant/ordermanager/domain/Money.java) holds the rule
(`SCALE = 2`, `ROUNDING = HALF_UP`) and the operations that need it: `of`, `percentage`, `sum`,
`ZERO`. All callers use it. A search for `setScale` / `RoundingMode` in `src/main` now finds them only
in `Money`.

**Benefit.** NFR-5 is implemented exactly once. Changing the policy (e.g. banker's rounding)
is a one-line change, and new code can't round differently by accident.

**Evidence.** `MoneyTest`; all pricing tests (rounding cases such as 10 % of 6.75 = 0.68) still pass.

---

## R3. Template Method for the discount strategies

**Before.** `HappyHourPricing`, `LoyaltyPricing` and `BulkOrderPricing` each implemented
`calculate()` with the same steps: subtotal → work out discountable amount → multiply by rate →
build `PricingResult`. Only the rate and the discountable amount differed.

**After.** New abstract class [`PercentageDiscountPricing`](../src/main/java/com/restaurant/ordermanager/domain/pricing/PercentageDiscountPricing.java):

```java
public abstract class PercentageDiscountPricing implements PricingStrategy {
    @Override
    public final PricingResult calculate(List<OrderLine> lines) {           // the fixed algorithm
        BigDecimal subtotal = PricingStrategy.subtotalOf(lines);
        BigDecimal discount = Money.percentage(discountableAmount(lines, subtotal), rate());
        return PricingResult.of(subtotal, discount);
    }
    protected abstract BigDecimal rate();                                    // step 1 varies
    protected abstract BigDecimal discountableAmount(List<OrderLine> lines,  // step 2 varies
                                                     BigDecimal subtotal);
}
```

Each strategy now states only what makes it different, e.g. `LoyaltyPricing`:
`rate() = 0.10`, `discountableAmount() = subtotal`. `calculate()` is `final`, so a subclass
cannot change the algorithm by mistake.

**Benefit.** No duplicated algorithm. A new "X % off Y" promotion is about 15 lines, and adds
**Template Method** as a 10th design pattern. It sits inside the Strategy family: callers still
see only `PricingStrategy`.

**Evidence.** `PricingStrategyTest` (every rule, rounding, the inclusive 100.00 BULK boundary)
and `pricing.feature` pass unchanged.

---

## R4. Specific business-rule exception

**Before** (`GlobalExceptionHandler`):

```java
@ExceptionHandler({InvalidOrderException.class, IllegalArgumentException.class})  // -> 400
```

`MenuItemFactory` threw `IllegalArgumentException`. But `IllegalArgumentException` is also what
the JDK and libraries throw on *programming errors*, and all of those would have been reported
to the client as "400 Bad Request: your fault".

**After.** New abstract [`BusinessRuleException`](../src/main/java/com/restaurant/ordermanager/domain/exception/BusinessRuleException.java),
with subclasses `InvalidOrderException` and the new `InvalidMenuItemException` (thrown by the
factory). The handler maps only `BusinessRuleException` to 400; anything unexpected stays a 500.

**Benefit.** Status codes tell the truth: 400 means the client broke a rule, 500 means we have a
bug. One handler covers all current and future business-rule exceptions.

**Evidence.** `MenuItemFactoryTest`, `MenuServiceTest`, `MenuControllerTest` and the Cucumber
"invalid price" scenario.

---

## R5. Move the ordering rules into `MenuItem`

**Before** (`OrderService.toOrderItem`): the facade asked the menu item for its data
and made the decisions itself:

```java
if (!menuItem.isAvailable()) throw new InvalidOrderException(...);
OrderItemComponent item = new BaseOrderItem(menuItem);
for (AddOn addOn : line.addOns()) {
    if (!menuItem.allows(addOn)) throw new InvalidOrderException(...);
    item = addOn.decorate(item);
}
```

**After.** The rule moved to [`MenuItem.toOrderItem(addOns)`](../src/main/java/com/restaurant/ordermanager/domain/menu/MenuItem.java). The service just loads and delegates:

```java
MenuItem menuItem = menuItemRepository.findById(id).orElseThrow(...);
return menuItem.toOrderItem(line.addOns());
```

**Benefit.** "Tell, don't ask" / Information Expert: availability and allowed add-ons are the
menu item's own data, so it owns the rule. The facade only coordinates, the rule can be unit
tested without mocks, and any future caller gets the same checks automatically.

**Evidence.** New `MenuItemTest`; `OrderServiceTest` and `place_order.feature` pass unchanged,
with the same error messages.

---

## R6. Fix the N+1 query problem

**Before.** `Order.lines` and `OrderLine.addOns` were `FetchType.EAGER`. For a list query,
Hibernate loaded the orders with one SELECT and then issued **one more SELECT per order** for
its lines.

**After.** Both collections are `LAZY`, and the Spring Data queries say exactly what to load
with an entity graph, which becomes a single SQL join:

```java
@EntityGraph(attributePaths = {"lines", "lines.addOns"})
List<Order> findAllByOrderByIdDesc();      // same for findById and findByStatusOrderByIdDesc
```

**Measured** with SQL logging (`GET /api/orders`, 3 orders × 2 lines):

| | SQL statements | For 100 orders |
|---|---|---|
| v1 (EAGER) | 4 (1 + 3) | 101 |
| v2 (entity graph) | **1** | **1** |

**Benefit.** The cost of listing orders no longer grows with the number of orders. Each query
states explicitly what it loads, instead of everything always being loaded.

**Evidence.** New `JpaOrderRepositoryTest` counts SQL statements with Hibernate statistics and
fails if more than one is issued, so the problem cannot silently come back.

---

## Result

| Metric | v1-tested | v2-refactored |
|---|---|---|
| Design patterns | 9 | **10** (+ Template Method) |
| Tests | 157 | **171** (all 157 originals still pass) |
| `setScale`/`RoundingMode` occurrences outside `Money` | 3 | **0** |
| SQL queries to list N orders | N + 1 | **1** |
| Notification sent for a rolled-back change | possible | **impossible** |
| Exceptions mapped to 400 | any `IllegalArgumentException` | only `BusinessRuleException` |

How the final code handles a request from start to finish is described in
[architecture.md §4](architecture.md#4-request-to-response-flow-post-apiorders).
