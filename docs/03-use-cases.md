# Use Cases — Help Desk Ticketing System

## Actors
| Actor | Description |
|---|---|
| Customer | Submits and follows up on support tickets |
| Agent | Any support employee: Tier 1 Agent, Tier 2 Specialist or Manager |
| Tier 1 Agent | First support level; can change a ticket's category before escalating |
| Tier 2 Specialist | Second support level, belongs to one department; can change a ticket's category before escalating |
| Manager | Final support level; cannot escalate further |
| System | Routes tickets, updates statuses, sends notifications |

## Ticket statuses
- **AWAITING_AGENT:** new tickets, and tickets where the customer has replied
- **AWAITING_CUSTOMER:** an agent has replied and is waiting on the customer
- **CLOSED:** closed by an agent or cancelled by the customer (final)

---

## UC-1 Select Acting User
**Actor:** Any user
**Requirements:** FR-1

**Main flow:**
1. User opens the application in the browser.
2. System shows a dropdown of sample users with their roles.
3. User selects a user.
4. System shows the home page for that user's role (UC-3).

**Alternate flows:**
- 3a. User switches to a different user at any time → system shows that user's home page.

**Postcondition:** The system acts as the selected user until it is changed.

```gherkin
Scenario: Acting as a customer shows the customer's tickets
  Given the application is running with sample data
  When I select the user "Alice"
  Then I see Alice's active tickets
```

---

## UC-2 Create a Ticket
**Actor:** Customer
**Requirements:** FR-5, FR-9

**Precondition:** A customer is the acting user.

**Main flow:**
1. Customer chooses to create a new ticket.
2. Customer enters a title, selects a category and enters a description.
3. System creates the ticket with status AWAITING_AGENT at the Tier 1 level.
4. System shows the new ticket in the customer's active ticket list.

**Alternate flows:**
- 2a. Title or description is empty → system shows an error and creates no ticket.

**Postcondition:** The ticket appears in the Tier 1 active ticket list.

```gherkin
Scenario: Customer creates a ticket
  Given I am acting as customer "Alice"
  When I create a ticket titled "Can't log in" in category "ACCOUNT"
  Then the ticket status is "AWAITING_AGENT"
  And the ticket appears in the Tier 1 active ticket list
```

---

## UC-3 View Tickets
**Actor:** Customer, Agent
**Requirements:** FR-2, FR-3, FR-6, FR-16

**Main flow (customer):**
1. System shows the customer's active tickets.
2. Customer selects a ticket.
3. System shows the ticket's ID, title, category, status, description and comments.

**Main flow (agent):**
1. System shows two lists:
    - **Active tickets:** unassigned tickets at the agent's level (and, for Tier 2, the department saved on the ticket when it was escalated)
    - **My tickets:** tickets assigned to the agent, ordered by the configured sorting rule
2. Agent selects a ticket.
3. System shows the ticket details and comments.

**Alternate flows:**
- 1a. There are no tickets → system shows an empty list message.

```gherkin
Scenario: Tier 2 specialist only sees tickets for their department
  Given a Tier 2 ticket in category "BILLING"
  And a Tier 2 ticket in category "TECHNICAL"
  When I act as the Tier 2 billing specialist
  Then my active ticket list contains only the "BILLING" ticket
```

---

## UC-4 Comment on a Ticket
**Actor:** Customer, Agent
**Requirements:** FR-9, FR-11, FR-12, FR-14, FR-15

**Precondition:** The ticket is not CLOSED.

**Main flow (agent comments):**
1. Agent opens a ticket from either list and writes a comment.
2. System saves the comment.
3. If the ticket has no assigned agent, system assigns it to this agent and removes it from the active tickets list.
4. System changes the status to AWAITING_CUSTOMER.
5. System notifies the customer.

**Main flow (customer comments):**
1. Customer opens their ticket and writes a comment.
2. System saves the comment.
3. System changes the status to AWAITING_AGENT.
4. If the ticket has an assigned agent, system notifies that agent.

**Alternate flows:**
- 1a. Comment is empty → system shows an error and saves nothing.
- 1b. Ticket is CLOSED → commenting is not available.

```gherkin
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
```

---

## UC-5 Unassign From a Ticket
**Actor:** Agent
**Requirements:** FR-13

**Precondition:** The ticket is assigned to the acting agent and not CLOSED.

**Main flow:**
1. Agent opens a ticket from "My tickets" and chooses to unassign.
2. System removes the agent from the ticket.
3. System returns the ticket to the active tickets list for its level and department.

**Postcondition:** The ticket is unassigned; its status does not change.

```gherkin
Scenario: Agent unassigns from a ticket
  Given a ticket assigned to "Dan"
  When "Dan" unassigns himself
  Then the ticket has no assigned agent
  And the ticket appears in the Tier 1 active ticket list
```

---

## UC-6 Escalate a Ticket
**Actor:** Tier 1 Agent, Tier 2 Specialist
**Requirements:** FR-7, FR-10

**Precondition:** The ticket is not CLOSED and is at the agent's level.

**Main flow:**
1. (Optional) Agent changes the ticket's category if it is wrong.
    - At Tier 1, this decides which Tier 2 department receives the ticket.
    - At Tier 2, this does not move the ticket to another department; it gives the Manager a more accurate category to diagnose the issue.
2. Agent chooses to escalate the ticket.
3. System moves the ticket to the next level:
    - Tier 1 → Tier 2, in the department that matches the ticket's category (the department is saved on the ticket at this point)
    - Tier 2 → Manager
4. System removes the current agent and sets the status to AWAITING_AGENT.
5. The ticket appears in the active tickets list of the new level.

**Alternate flows:**
- 2a. The ticket is at the Manager level → system rejects the escalation: "Ticket is already at the highest level."

**Postcondition:** The ticket is unassigned at the next level.

```gherkin
Scenario: Tier 1 escalates to the matching Tier 2 department
  Given a Tier 1 ticket in category "BILLING" assigned to "Dan"
  When "Dan" escalates the ticket
  Then the ticket level is "TIER_2"
  And the ticket appears in the billing department's active ticket list

Scenario: Manager cannot escalate
  Given a ticket at the "MANAGER" level
  When the manager tries to escalate it
  Then the escalation is rejected
```

---

## UC-7 Close a Ticket
**Actor:** Agent
**Requirements:** FR-8, FR-9

**Precondition:** The ticket is assigned to the acting agent and not CLOSED.

**Main flow:**
1. Agent chooses to close the ticket.
2. System sets the status to CLOSED.
3. System removes the ticket from all active lists.

**Postcondition:** The ticket is CLOSED; no further comments or actions are allowed.

```gherkin
Scenario: Agent closes a ticket
  Given a ticket assigned to "Dan" in status "AWAITING_AGENT"
  When "Dan" closes the ticket
  Then the ticket status is "CLOSED"
```

---

## UC-8 Cancel a Ticket
**Actor:** Customer
**Requirements:** FR-4

**Precondition:** The ticket belongs to the acting customer.

**Main flow:**
1. Customer chooses to cancel a ticket.
2. System asks for confirmation.
3. Customer confirms.
4. System sets the status to CLOSED and removes the ticket from the customer's active list.

**Alternate flows:**
- 3a. Customer does not confirm → nothing changes.
- 1a. Ticket is already CLOSED → cancelling is not available.

```gherkin
Scenario: Customer cancels a ticket
  Given a ticket from "Alice" in status "AWAITING_AGENT"
  When "Alice" cancels the ticket
  Then the ticket status is "CLOSED"
```

---

## UC-9 Undo a Comment
**Actor:** Agent
**Requirements:** FR-17

**Precondition:** The agent's most recent comment on the ticket was posted less than 1 minute ago.

**Main flow:**
1. Agent chooses to undo their last comment.
2. System removes the comment.
3. System reverses the changes the comment caused: the previous status is restored, and if the comment claimed the ticket (UC-4, step 3), the agent is unassigned again.

**Alternate flows:**
- 1a. More than 1 minute has passed → undo is not available.
- 1b. The customer has replied since the comment → undo is not available.

```gherkin
Scenario: Undo restores the previous state
  Given an unassigned ticket in status "AWAITING_AGENT"
  And agent "Dan" commented on it 10 seconds ago
  When "Dan" undoes his comment
  Then the comment is removed
  And the ticket status is "AWAITING_AGENT"
  And the ticket has no assigned agent
```

---

## UC-10 View Notifications
**Actor:** Customer, Agent
**Requirements:** FR-14, FR-15, FR-18

**Main flow:**
1. System shows a bell icon at the top of every page, with a count of unread notifications.
2. User clicks the bell.
3. System shows a small popup listing the user's notifications, newest first, each with a short message and the ticket it refers to.
4. User selects a notification.
5. System opens that ticket and marks the notification as read.

**Alternate flows:**
- 3a. User has no notifications → popup shows "No notifications."
- 4a. User closes the popup without selecting one → notifications stay unread.

```gherkin
Scenario: Customer sees a notification after an agent comments
  Given a ticket from "Alice" assigned to "Dan"
  And "Dan" has commented on the ticket
  When I act as "Alice"
  Then the bell shows 1 unread notification
  When I open the notification
  Then I see the ticket
  And the bell shows 0 unread notifications
```

---

![Use Case Diagram](uml-diagrams/use-case-image.png)

---

## Traceability
| Requirement | Use case |
|---|---|
| FR-1 | UC-1 |
| FR-2, FR-3, FR-6, FR-16 | UC-3 |
| FR-4 | UC-8 |
| FR-5 | UC-2 |
| FR-7, FR-10 | UC-6 |
| FR-8 | UC-7 |
| FR-9 | UC-2, UC-4, UC-7 |
| FR-11, FR-12 | UC-4 |
| FR-13 | UC-5 |
| FR-14, FR-15 | UC-4, UC-10 |
| FR-17 | UC-9 |
| FR-18 | UC-10 |
| NFR-1 – NFR-4 | Whole system |