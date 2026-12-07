Feature: UC-4 Comment on a ticket
  Customers and agents comment on open tickets; the first agent comment claims the ticket (FR-9, FR-11, FR-12, FR-14, FR-15).

  Scenario: First agent comment claims the ticket
    Given an unassigned ticket from "Alice" in status "AWAITING_AGENT"
    When Tier 1 agent "Dan" comments "Have you tried resetting your password?"
    Then the ticket is assigned to "Dan"
    And the ticket status is "AWAITING_CUSTOMER"
    And "Alice" receives a notification

  Scenario: Customer reply returns the ticket to the agent
    Given a ticket from "Alice" assigned to "Dan" in status "AWAITING_CUSTOMER"
    When "Alice" comments "That didn't work"
    Then the ticket status is "AWAITING_AGENT"
    And "Dan" receives a notification

  Scenario: Empty comment is rejected
    Given an unassigned ticket from "Alice" in status "AWAITING_AGENT"
    When Tier 1 agent "Dan" comments ""
    Then the action is rejected with "Comment cannot be empty."
    And the ticket has no assigned agent
