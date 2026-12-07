Feature: UC-6 Escalate a ticket
  Tickets move Tier 1 -> Tier 2 (department by category) -> Manager (FR-7, FR-10).

  Scenario: Tier 1 escalates to the matching Tier 2 department
    Given a Tier 1 ticket in category "BILLING" assigned to "Dan"
    When "Dan" escalates the ticket
    Then the ticket level is "TIER2"
    And the ticket appears in the billing department's active ticket list

  Scenario: Tier 1 changes the category before escalating
    Given a Tier 1 ticket in category "BILLING" assigned to "Dan"
    When "Dan" changes the category to "TECHNICAL"
    And "Dan" escalates the ticket
    Then the ticket appears in the technical department's active ticket list

  Scenario: Manager cannot escalate
    Given a ticket at the "MANAGER" level
    When the manager tries to escalate it
    Then the escalation is rejected
