Feature: UC-1 Select acting user
  Any user can choose which sample user to act as, without logging in (FR-1).

  Scenario: Acting as a customer shows the customer's tickets
    Given the application is running with sample data
    And "Alice" has a ticket titled "Printer is on fire"
    When I select the user "Alice"
    Then I see Alice's active tickets

  Scenario: Switching to an agent shows the agent's home page
    Given the application is running with sample data
    And I select the user "Alice"
    When I select the user "Dan"
    Then I see the agent ticket lists
