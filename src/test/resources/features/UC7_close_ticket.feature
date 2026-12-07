Feature: UC-7 Close a ticket
  The assigned agent closes a ticket (FR-8, FR-9).

  Scenario: Agent closes a ticket
    Given a ticket assigned to "Dan" in status "AWAITING_AGENT"
    When "Dan" closes the ticket
    Then the ticket status is "CLOSED"

  Scenario: Closed ticket cannot be commented on
    Given a ticket assigned to "Dan" in status "AWAITING_AGENT"
    When "Dan" closes the ticket
    And "Alice" comments "One more thing"
    Then the action is rejected with "Ticket is closed."
