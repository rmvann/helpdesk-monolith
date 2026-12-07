# Prompts

## Initial Generation

**Prompt:**
> Read AGENTS.md and all files in docs/ and then build the full application described there with all use cases, using the design patterns in docs/05-design-patterns.md.
Before writing any code, show me your plan for the package structure, the main classes for each layer and pattern, and the list of files you'll create. Wait for my approval before building.
When building, finish by running ./mvnw test and fixing any failures.

## Refactoring

**Prompt:**
> Code refactoring:
Behavior must not change and all tests must keep passing.
Permission rules (can agent work on, canview, etc.) are spread across TicketService, CommentService, and actionsFor, which duplicates them for the buttons. Move them all into one new class, TicketAccessPolicy, which includes canView, canComment, canEscalate, canChangeCategory, canClose, canCancel, canUnassign, canUndo. Have the services and actionsFor use it. Keep the same exceptions and messages. Add TicketAccessPolicyTest which is used by TicketService & CommentService.
Show me the plan first.