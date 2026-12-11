Feature: Pricing strategies
  As a waiter I want to apply the right promotion to an order,
  so that customers are charged consistently.
  (FR-9; Strategy pattern)

  Background:
    Given the restaurant has its sample menu

  Scenario Outline: <pricing> pricing for <quantity> x <item>
    When the waiter places an order for <quantity> x "<item>" with pricing "<pricing>"
    Then the response status is 201
    And the order totals are subtotal <subtotal>, discount <discount>, total <total>

    Examples: one example per rule, plus the BULK boundary
      | pricing    | item             | quantity | subtotal | discount | total |
      | STANDARD   | Burger           | 2        | 18.00    | 0.00     | 18.00 |
      | LOYALTY    | Burger           | 2        | 18.00    | 1.80     | 16.20 |
      | HAPPY_HOUR | Cola             | 4        | 10.00    | 2.00     | 8.00  |
      | HAPPY_HOUR | Burger           | 2        | 18.00    | 0.00     | 18.00 |
      | BULK       | Margherita Pizza | 9        | 99.00    | 0.00     | 99.00 |
      | BULK       | Espresso         | 50       | 100.00   | 15.00    | 85.00 |
      | BULK       | Margherita Pizza | 10       | 110.00   | 16.50    | 93.50 |
