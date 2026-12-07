Feature: UC-9 Undo a comment
  An agent undoes their latest comment within 1 minute (FR-17).

  Scenario: Undo restores the previous state
    Given an unassigned ticket in status "AWAITING_AGENT"
    And agent "Dan" commented on it 10 seconds ago
    When "Dan" undoes his comment
    Then the comment is removed
    And the ticket status is "AWAITING_AGENT"
    And the ticket has no assigned agent

  Scenario: Undo is not available after 1 minute
    Given an unassigned ticket in status "AWAITING_AGENT"
    And agent "Dan" commented on it 70 seconds ago
    When "Dan" undoes his comment
    Then the action is rejected with "Undo is no longer available."
    And the ticket is assigned to "Dan"

  Scenario: Undo is not available after the customer replied
    Given an unassigned ticket in status "AWAITING_AGENT"
    And agent "Dan" commented on it 10 seconds ago
    And "Alice" comments "That didn't work"
    When "Dan" undoes his comment
    Then the action is rejected with "Undo is no longer available."
