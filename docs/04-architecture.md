# Architecture — Help Desk Ticketing System

## Architectural Style
Monolithic application, run on a single computer. 
A single spring boot application with a single database run and populated locally.
Deployed as a single JAR file.
Each application layer calls the layer below but never above.

## Layers
| Layer | Responsibility |
|---|---|
| Presentation | Handles browser requests, Thymeleaf pages, input validation |
| Service | Carries out each use case and applies the help desk rules |
| Data Access | Saves and loads data in H2 |

## Data Model

The system stores four entities in a single shared H2 database.

| Entity | Key fields | Notes |
|---|---|---|
| **User** | id, name, role, department | Role is CUSTOMER, TIER1, TIER2 or MANAGER. Department applies to Tier 2 specialists only. |
| **Ticket** | id, title, description, category, status, level, department, createdAt | Status is AWAITING_AGENT, AWAITING_CUSTOMER or CLOSED. Level is TIER1, TIER2 or MANAGER. Department is saved when the ticket is escalated to Tier 2. |
| **Comment** | id, text, createdAt | createdAt is used to allow undo within 1 minute. |
| **Notification** | id, message, read, createdAt | read is used for the unread count on the bell icon. |

### Relationships
- A **Ticket** belongs to one **customer** (User).
- A **Ticket** has zero or one **assigned agent** (User). An unassigned ticket appears in the active tickets list for its level.
- A **Ticket** has many **Comments**; each Comment has one **author** (User).
- A **Notification** is sent to one **recipient** (User) and refers to one **Ticket**.

## Deployment

The application is packaged and run as a single deployable unit.

- **Artifact:** one executable JAR (`helpdesk-monolith.jar`) built by Maven.
- **Runtime:** Java 25. The JAR contains an embedded Tomcat web server, so no separate server needs to be installed.
- **Database:** H2 runs in memory inside the same process. It is created at startup, filled with sample data, and cleared when the application stops.
- **Access:** users open `http://localhost:8080` in a web browser.

### Running
| Purpose | Command |
|---|---|
| Run from source | `./mvnw spring-boot:run` |
| Build the JAR | `./mvnw package` |
| Run the JAR | `java -jar target/helpdesk-monolith.jar` |
| Run all tests | `./mvnw test` |

## Key Design Decisions

| Decision | Why | Trade-off |
|---|---|---|
| Layered structure (Presentation → Service → Data Access) | Each layer has one job; controllers stay thin | More classes than putting logic in controllers |
| H2 in-memory database | No setup; same sample data on every run | Data is lost on restart |
| Thymeleaf server-rendered pages | Everything stays in one Java project | Less interactive than a JavaScript front end |
| "Acting as" dropdown instead of login | Easy to demo and test every role | No real security |
| Agents claim tickets by commenting | Simple, realistic queue workflow | No automatic workload balancing |
| Department saved on the ticket at escalation | Tier 2 can change category without the ticket leaving their list | One extra field to keep consistent |

## Request Flow (example: agent comments on a ticket)

1. **Browser** sends `POST /tickets/42/comments` with the comment text.
2. **Presentation:** the ticket controller validates the input and calls the ticket service.
3. **Service:** loads the ticket and the acting user, then applies the rules:
    - claims the ticket if it has no agent
    - sets the status to AWAITING_CUSTOMER
    - adds the comment
    - creates a notification for the customer
4. **Data Access:** repositories save the ticket, comment and notification to H2.
5. **Presentation:** the controller redirects to `/tickets/42`, and Thymeleaf renders the updated ticket page.