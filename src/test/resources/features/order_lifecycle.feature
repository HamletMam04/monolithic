Feature: Order lifecycle and notifications
  As restaurant staff I want every order to move through a fixed lifecycle,
  so that food is not served before it is cooked and everyone is kept informed.
  (UC-5 Advance in kitchen, UC-6 Serve, UC-7 Cancel, UC-8 View; State and Observer patterns)

  Background:
    Given the restaurant has its sample menu
    And an order has been placed for table 8 with 1 x "Burger"

  Scenario: An order goes from placed to served and the customer is notified at every step
    Then the kitchen display shows the order
    When the kitchen starts preparing the order
    Then the order status is "PREPARING"
    When the kitchen marks the order ready
    Then the order status is "READY"
    And the kitchen display does not show the order
    When the waiter serves the order
    Then the order status is "SERVED"
    And the customer has received these notifications:
      | Order <number> received for table 8                |
      | Order <number> is being prepared                   |
      | Order <number> is ready                            |
      | Order <number> has been served. Enjoy your meal!   |

  Scenario: An order can be cancelled while the kitchen is preparing it
    When the kitchen starts preparing the order
    And the waiter cancels the order
    Then the response status is 200
    And the order status is "CANCELLED"
    And the kitchen display does not show the order

  Scenario: Orders can be listed by status
    When the manager lists orders with status "PLACED"
    Then the response status is 200
    And the list contains the order
    And every order in the list has status "PLACED"

  Scenario Outline: Illegal transition: <action> is rejected when the order is <status>
    Given an order in status "<status>"
    When the "<action>" action is requested
    Then the response status is 409
    And the error message contains "in status <status>"
    And the stored order is still "<status>"

    Examples:
      | status    | action          |
      | PLACED    | mark-ready      |
      | PLACED    | serve           |
      | PREPARING | start-preparing |
      | PREPARING | serve           |
      | READY     | cancel          |
      | SERVED    | cancel          |
      | SERVED    | start-preparing |
      | CANCELLED | start-preparing |
      | CANCELLED | serve           |
