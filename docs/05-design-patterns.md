# Design Patterns — Help Desk Ticketing System

| Pattern | Type | Requirements | Why it was used | Location |
|---|---|---|---|---|
| State | Behavioral | FR-4, FR-8, FR-9, FR-11 | Each ticket status allows different actions; each status's rules live in one class instead of repeated if/else checks | `domain/state/TicketState.java`, with `AwaitingAgentState`, `AwaitingCustomerState` and `ClosedState` (shared rules in `OpenTicketState`) |
| Chain of Responsibility | Behavioral | FR-7 | Escalation passes tickets through ordered levels (Tier 1 → Tier 2 → Manager), each with its own rules | `service/escalation/EscalationHandler.java`, with the Tier 1, Tier 2 and Manager handlers, linked in `EscalationChainConfig` |
| Strategy | Behavioral | FR-16 | Ticket list sorting rules are interchangeable and can be added without changing existing code | `service/sorting/TicketSortStrategy.java`, with 4 sorting options, picked by `TicketSorter` |
| Observer | Behavioral | FR-14, FR-15, FR-18 | Notifications react to new comments without the comment code knowing about them | `service/notification/CommentObserver.java` → `NotificationObserver` |
| Command | Behavioral | FR-11, FR-17 | Each comment knows how to undo itself, including the status change and claim it caused | `service/command/CommentCommand.java` → `AddCommentCommand` and `CommandHistory` |
| Factory | Creational | FR-5, FR-9 | Every new ticket is created with the same correct starting values in one place | `service/TicketFactory.java` |
| Repository | Data access | All | Keeps database code out of business logic and allows mocking in tests | The four interfaces in `repository/` |
| Singleton | Creational | FR-9 | Each TicketStatus maps to one shared, stateless TicketState instance reused by every ticket | The `INSTANCE` field in each of the three state classes |