# Design Patterns — Help Desk Ticketing System

| Pattern | Type | Requirements | Why it was used | Location |
|---|---|---|---|---|
| State | Behavioral | FR-4, FR-8, FR-9, FR-11 | Each ticket status allows different actions; each status's rules live in one class instead of repeated if/else checks | _TBD_ |
| Chain of Responsibility | Behavioral | FR-7 | Escalation passes tickets through ordered levels (Tier 1 → Tier 2 → Manager), each with its own rules | _TBD_ |
| Strategy | Behavioral | FR-16 | Ticket list sorting rules are interchangeable and can be added without changing existing code | _TBD_ |
| Observer | Behavioral | FR-14, FR-15, FR-18 | Notifications react to new comments without the comment code knowing about them | _TBD_ |
| Command | Behavioral | FR-11, FR-17 | Each comment knows how to undo itself, including the status change and claim it caused | _TBD_ |
| Factory | Creational | FR-5, FR-9 | Every new ticket is created with the same correct starting values in one place | _TBD_ |
| Repository | Structural | All | Keeps database code out of business logic and allows mocking in tests | _TBD_ |