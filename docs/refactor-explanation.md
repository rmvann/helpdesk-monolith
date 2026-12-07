# Refactor

## Problem
The initial draft had the user permissions and ticket actions combined into one file, TicketService.
The CommentService file also duplicated some of these permission checks and used some of the functions inside TicketService to check its permissions.
This does not properly separate class responsibility, causing TicketService to be too large and violate the single responsibility principle in SOLID.

## Solution
TicketService's permission checks were moved into a separate class, TicketAccessPolicy.
The new class will be called upon by TicketService and CommentService.

## Benefit
- Each permission rule is defined in one place.
- The page buttons and the enforced rules always match, since they use the same methods.
- `TicketService` is smaller and focused on ticket actions only.
- Permission rules can be tested directly in `TicketAccessPolicyTest`.