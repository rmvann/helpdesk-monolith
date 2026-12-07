# Requirements — Help Desk Ticketing System

## Functional Requirements
| ID | Requirement |
|---|---|
| FR-1 | The system shall allow the user to choose which sample user to act as, without authentication. |
| FR-2 | The system shall show a customer a list of their active tickets. |
| FR-3 | The system shall allow a customer to view the details and comments of their own tickets. |
| FR-4 | The system shall allow a customer to cancel their own ticket while it is AWAITING_AGENT or AWAITING_CUSTOMER and the system will change it to CLOSED. |
| FR-5 | The system shall allow a customer to create a new ticket with a title, category, and description. |
| FR-6 | The system shall show an agent a list of all active tickets for their corresponding level/department, and a list of tickets they are currently assigned to with comments. |
| FR-7 | The system shall allow an agent to escalate a ticket from Tier 1 -> Tier 2 -> Manager with Tier 2 department being selected based on ticket category. |
| FR-8 | The system shall allow an agent to mark a ticket as CLOSED. |
| FR-9 | The system shall mark newly created tickets as AWAITING_AGENT, tickets awaiting customer response as AWAITING_CUSTOMER, and return to AWAITING_AGENT when customers respond. Closed tickets are marked as CLOSED. |
| FR-10 | The system shall allow an agent to change a tickets category before escalating. |
| FR-11 | The system shall allow a customer or agent to add a comment to any of their listed active tickets, and the system will change status accordingly. |
| FR-12 | The system shall assign the agent who first comments on a support ticket as the ticket's agent, removing them from the main active tickets list. |
| FR-13 | The system shall allow agents to unassign themselves from any of their assigned tickets, putting them back in the main active tickets list. |
| FR-14 | The system will notify a customer when one of their tickets has been commented on by an agent. |
| FR-15 | The system will notify an agent when one of their assigned tickets has been commented on by a customer. |
| FR-16 | The system shall allow sorting of an agent's assigned ticket list based on a configurable sorting rule. |
| FR-17 | The system shall allow an agent to undo their most recent comment on a ticket within 1 minute of submission. |
| FR-18 | The system shall show a bell icon with an unread notification count, and a popup listing a user's notifications. |


## Non-Functional Requirements
| ID | Requirement |
|---|---|
| NFR-1 | The system shall run with one command. |
| NFR-2 | The system shall be displayed through the computer's browser with localhost. |
| NFR-3 | The system will load sample data on startup. |
| NFR-4 | The system shall respond to page requests within 1 second when running locally with the sample data. |