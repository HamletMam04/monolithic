Feature: Menu management
  As a manager I want to maintain the menu,
  so that waiters can only order dishes the kitchen can actually make.
  (UC-1 Add menu item, UC-2 Change availability, UC-3 Browse menu; Factory pattern)

  Background:
    Given the restaurant has its sample menu

  Scenario: Waiter browses the available menu
    When the waiter browses the available menu
    Then the response status is 200
    And the menu contains "Burger" in category "MAIN"
    And the menu contains "Cola" in category "DRINK"
    And the menu contains "Tiramisu" in category "DESSERT"

  Scenario Outline: The factory creates the right kind of item for each category
    When the manager adds a "<category>" item "<name>" priced <price>
    Then the response status is 201
    And the item is available
    And the new item allows the add-ons "<addOns>"

    Examples:
      | category | name          | price | addOns                               |
      | MAIN     | Lasagne       | 12.50 | EXTRA_CHEESE, EXTRA_SAUCE, LARGE_SIZE |
      | DRINK    | Iced Tea      | 3.20  | LARGE_SIZE                           |
      | DESSERT  | Cheesecake    | 5.80  | EXTRA_SAUCE, LARGE_SIZE              |

  Scenario: A menu item with an invalid price is rejected
    When the manager adds a "MAIN" item "Free Lunch" priced 0.00
    Then the response status is 400
    And the error message contains "price"

  Scenario: An unavailable item disappears from the available menu
    Given the manager adds a "DRINK" item "Seasonal Punch" priced 4.00
    When the manager marks "Seasonal Punch" as unavailable
    Then the response status is 200
    When the waiter browses the available menu
    Then the menu does not contain "Seasonal Punch"
