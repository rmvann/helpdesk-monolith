Feature: UC-3 View tickets
  Customers see their own tickets; agents see the tickets for their level and department (FR-2, FR-3, FR-6, FR-16).

  Scenario: Tier 2 specialist only sees tickets for their department
    Given a Tier 2 ticket in category "BILLING"
    And a Tier 2 ticket in category "TECHNICAL"
    When I act as the Tier 2 billing specialist
    Then my active ticket list contains only the "BILLING" ticket

  Scenario: Agent sorts the active ticket list
    Given a Tier 1 ticket titled "Older problem" created 10 minutes ago
    And a Tier 1 ticket titled "Newer problem" created 1 minute ago
    When I act as "Dan"
    And I sort my active tickets by "newest"
    Then my active tickets are in the order "Newer problem", "Older problem"

  Scenario: Tier 2 specialist keeps a ticket after changing its category
    Given a Tier 2 ticket in category "BILLING"
    When I act as the Tier 2 billing specialist
    And I change the category of the ticket to "TECHNICAL"
    Then my active ticket list contains only the "BILLING" ticket

  Scenario: Customer sees ticket details and comments
    Given a ticket from "Alice" assigned to "Dan"
    And "Dan" has commented on the ticket
    When I act as "Alice"
    And I open the ticket
    Then I see the ticket
    And I see the comment from "Dan"

  Scenario: Tier 1 agent cannot open a Tier 2 ticket
    Given a Tier 2 ticket in category "BILLING"
    When I act as "Dan"
    And I open the ticket
    Then the ticket is not found

  Scenario: Manager sees every ticket
    Given a Tier 2 ticket in category "BILLING"
    And a ticket at the "MANAGER" level
    When the manager lists all tickets using "oldest"
    Then the list contains the "BILLING" and "MANAGER" tickets
