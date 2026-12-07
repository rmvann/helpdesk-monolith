Feature: UC-10 View notifications
  A bell icon shows unread notifications; opening one shows the ticket (FR-14, FR-15, FR-18).

  Scenario: Customer sees a notification after an agent comments
    Given a ticket from "Alice" assigned to "Dan"
    And "Dan" has commented on the ticket
    When I act as "Alice"
    Then the bell shows 1 unread notification
    When I open the notification
    Then I see the ticket
    And the bell shows 0 unread notifications

  Scenario: User without notifications sees an empty popup
    Given the application is running with sample data
    When I act as "Bob"
    Then the bell shows 0 unread notifications
    And the popup says "No notifications."
