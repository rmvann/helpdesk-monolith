# Help Desk Monolith

A help desk ticketing system built as a single Spring Boot application.
Customers submit tickets; support agents comment on, claim, escalate and close them.

## Features
- **No login:** choose which sample user to act as from the dropdown at the top of every page.
- **Customers** create tickets, comment on them and cancel them.
- **Agents** work in three levels:
  - **Tier 1** handles new tickets.
  - **Tier 2** is split into Account, Billing and Technical departments; an escalated ticket goes to the department that matches its category.
  - **Manager** handles critical tickets and can see every ticket.
- **Claiming:** the first agent to comment on a ticket is assigned to it. Agents can unassign themselves, change the category, escalate, close, and undo their last comment within 1 minute.
- **Notifications:** a bell icon shows unread notifications when the other side of a ticket comments.
- **Sorting:** agents can sort their ticket lists (oldest first, newest first, or tickets awaiting their reply first).

Ticket statuses are `AWAITING_AGENT`, `AWAITING_CUSTOMER` and `CLOSED`.

## Tech stack
Java 25, Spring Boot 4, Spring Web + Thymeleaf, Spring Data JPA, H2 (in-memory), JUnit 5 + Mockito, Cucumber.

## Running the application
You need Java 25 or newer. The Maven wrapper downloads everything else.

```bash
./mvnw spring-boot:run
```

Then open http://localhost:8080 and pick a user to act as.

The database lives in memory. Sample users and tickets are loaded at startup, and everything resets when the application stops.

| User | Role |
|---|---|
| Alice, Bob, Carol | Customer |
| Dan, Eve | Tier 1 Agent |
| Frank / Grace / Hank | Tier 2 Specialist (Billing / Technical / Account) |
| Maria | Manager |

To inspect the database, open the H2 console at http://localhost:8080/h2-console with:
- JDBC URL: `jdbc:h2:mem:helpdesk`
- User: `sa`
- Password: empty

## Building and running the JAR
```bash
./mvnw package
```

```bash
java -jar target/helpdesk-monolith.jar
```

## Tests
```bash
./mvnw test
```

This runs the unit tests and the Cucumber acceptance tests. There is one feature file per use case in `src/test/resources/features/`.

## Documentation
Requirements, use cases, architecture and design patterns are in [`docs/`](docs/).
