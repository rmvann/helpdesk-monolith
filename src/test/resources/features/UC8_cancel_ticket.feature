Feature: UC-8 Cancel a ticket
  A customer cancels their own open ticket (FR-4).

  Scenario: Customer cancels a ticket
    Given a ticket from "Alice" in status "AWAITING_AGENT"
    When "Alice" cancels the ticket
    Then the ticket status is "CLOSED"
    And the ticket is not in "Alice"'s active tickets

  Scenario: Closed ticket cannot be cancelled
    Given a ticket from "Alice" in status "CLOSED"
    When "Alice" cancels the ticket
    Then the action is rejected with "Ticket is closed."
