Feature: Place an order
  As a waiter I want to place an order with add-ons for a table,
  so that the kitchen knows exactly what to cook and the bill is correct.
  (UC-4 Place order; Builder, Decorator, Strategy, Singleton, Facade, Repository patterns)

  Background:
    Given the restaurant has its sample menu

  Scenario: Place an order with add-ons during happy hour
    When the waiter places an order for table 5 with pricing "HAPPY_HOUR":
      | item   | quantity | addOns                   |
      | Burger | 2        | LARGE_SIZE, EXTRA_CHEESE |
      | Cola   | 2        |                          |
    Then the response status is 201
    And the order status is "PLACED"
    And the order has an order number
    And order line 1 is "Burger + extra cheese + large" at 12.50 each
    And order line 2 is "Cola" at 2.50 each
    And the order totals are subtotal 30.00, discount 1.00, total 29.00

  Scenario: An add-on that does not fit the item is rejected
    When the waiter places an order for table 3 with pricing "STANDARD":
      | item | quantity | addOns       |
      | Cola | 1        | EXTRA_CHEESE |
    Then the response status is 400
    And the error message contains "EXTRA_CHEESE is not allowed for 'Cola'"

  Scenario: An unknown menu item is rejected
    When the waiter places an order for table 3 with menu item id 9999
    Then the response status is 404
    And the error message contains "Menu item 9999 not found"

  Scenario: An unavailable menu item cannot be ordered
    Given the manager adds a "DESSERT" item "Sold-out Pie" priced 5.00
    And the manager marks "Sold-out Pie" as unavailable
    When the waiter places an order for table 2 with 1 x "Sold-out Pie"
    Then the response status is 400
    And the error message contains "is not available"

  Scenario: An order without lines is rejected
    When the waiter places an order for table 4 with no lines
    Then the response status is 400
    And the error message contains "lines: must not be empty"

  Scenario: A table number outside 1-50 is rejected
    When the waiter places an order for table 51 with 1 x "Burger"
    Then the response status is 400
    And the error message contains "tableNumber"
