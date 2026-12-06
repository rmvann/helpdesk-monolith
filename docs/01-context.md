# Context — Help Desk Ticketing System

## Overview
Ticket handling system for a help desk / user support department at a company.
Tickets will have a status, and will be escalated to the next level of support when it cannot be solved by the current agent.

## Users
| Actor | Description |
|---|---|
| Customer | User that submits support ticket |
| Tier 1 Agent | Handles common, low-priority tickets |
| Tier 2 Specialist | Handles more complicated requests, routed based on department |
| Manager | Handles critical tickets |
| System | Routes tickets, notifies users, stores tickets in database |

## Features
- User ticket submission
- Ticket state tracking and behavior
- Ticket escalation
- Ticket update notifications
- Web interface

## Constraints and Assumptions
- Single command to run, user will be able to view gui in browser
- In-memory database with sample data loaded on startup, which resets on restart
- No authentication; the user is chosen from a dropdown
- Single organization and support team

## Technology
Java 25, Spring Boot, Maven, H2, Thymeleaf, JUnit 5, Cucumber

- H2 for database storage
- Thymeleaf for local web GUI
- Cucumber for acceptance tests
- JUnit 5 for unit tests