Feature: UC-5 Unassign from a ticket
  An agent gives a ticket back to the active ticket list (FR-13).

  Scenario: Agent unassigns from a ticket
    Given a ticket assigned to "Dan"
    When "Dan" unassigns himself
    Then the ticket has no assigned agent
    And the ticket appears in the Tier 1 active ticket list

  Scenario: Agent cannot unassign from another agent's ticket
    Given a ticket assigned to "Dan"
    When "Eve" unassigns herself
    Then the action is rejected with "This ticket is not assigned to you."
    And the ticket is assigned to "Dan"
