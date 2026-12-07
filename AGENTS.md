# Help Desk Monolith

Help desk ticketing system for a final project.
Customers submit tickets; agents comment on, claim, escalate and close them.
Prefer clear, readable code over clever code.

## Read first
- `docs/01-context.md` — overview, users, scope, constraints
- `docs/02-requirements.md` — FR-* and NFR-* requirements
- `docs/03-use-cases.md` — UC-1 … UC-10 with Given/When/Then scenarios
- `docs/04-architecture.md` — layers, data model, deployment, design decisions
- `docs/05-design-patterns.md` - design patterns to be implemented and usage

If a request conflicts with these docs, tell me before modifying code.

## Stack
- Java 25, Spring Boot 4.x, Maven wrapper (`./mvnw`)
- Spring Web + Thymeleaf (server-rendered pages)
- Spring Data JPA + H2 in-memory (`jdbc:h2:mem:helpdesk`)
- JUnit 5 + Mockito (unit tests), Cucumber (acceptance tests)
- Base package: `com.rv.helpdeskmonolith`
- No Lombok
- Sample data is created at startup by a `DataSeeder` class (CommandLineRunner) using the repositories
- Use records for submitted form data; JPA entities may be passed directly to templates

## Commands
- Run: `./mvnw spring-boot:run` → http://localhost:8080 (H2 console at `/h2-console`)
- Test: `./mvnw test`
- Build: `./mvnw package` → `target/helpdesk-monolith.jar`

## Rules
1. Follow the three layers in `docs/04-architecture.md`: controllers → services → repositories. No business logic in controllers or templates.
2. Every public service method gets unit tests (success and at least one failure case).
3. Every use case gets one Cucumber feature file: `src/test/resources/features/UCn_<name>.feature`, based on its Given/When/Then scenario.
4. Run `./mvnw test` after changes and fix failures before saying you're done.
5. Don't add dependencies without explaining why.
6. Don't edit files in `docs/`.
7. End each task with a suggested commit message (`feat:`, `fix:`, `refactor:`, `test:`).
8. Mark each design pattern with a comment on its main type: `// PATTERN: <Name> — <reason>`.