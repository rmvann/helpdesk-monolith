# Design Patterns — Help Desk Ticketing System

| Pattern | Type | Requirements | Why it was used | Location |
|---|---|---|---|---|
| State | Behavioral | FR-4, FR-8, FR-9, FR-11 | Each ticket status allows different actions; each status's rules live in one class instead of repeated if/else checks | TicketState.java, with AwaitingAgentState, AwaitingCustomerState and ClosedState |
| Chain of Responsibility | Behavioral | FR-7 | Escalation passes tickets through ordered levels (Tier 1 → Tier 2 → Manager), each with its own rules | 	The three state classes, each with a shared INSTANCE |
| Strategy | Behavioral | FR-16 | Ticket list sorting rules are interchangeable and can be added without changing existing code | EscalationHandler.java, with the Tier1, Tier2 and Manager handlers |
| Observer | Behavioral | FR-14, FR-15, FR-18 | Notifications react to new comments without the comment code knowing about them | TicketSortStrategy.java, with 4 sorting options, picked by TicketSorter |
| Command | Behavioral | FR-11, FR-17 | Each comment knows how to undo itself, including the status change and claim it caused | CommentObserver.java → NotificationObserver |
| Factory | Creational | FR-5, FR-9 | Every new ticket is created with the same correct starting values in one place | CommentCommand.java → AddCommentCommand and CommandHistory |
| Repository | Structural | All | Keeps database code out of business logic and allows mocking in tests | TicketFactory.java |
| Singleton | Creational | FR-9 | Each TicketStatus maps to one shared, stateless TicketState instance reused by every ticket | The four interfaces in repository/ |