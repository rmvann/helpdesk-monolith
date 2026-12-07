Feature: UC-2 Create a ticket
  A customer creates a ticket with a title, category and description (FR-5, FR-9).

  Scenario: Customer creates a ticket
    Given I am acting as customer "Alice"
    When I create a ticket titled "Can't log in" in category "ACCOUNT"
    Then the ticket status is "AWAITING_AGENT"
    And the ticket appears in the Tier 1 active ticket list

  Scenario: Ticket without a title is rejected
    Given I am acting as customer "Alice"
    When I create a ticket titled "" in category "ACCOUNT"
    Then the action is rejected with "Title is required."
    And no ticket is created
