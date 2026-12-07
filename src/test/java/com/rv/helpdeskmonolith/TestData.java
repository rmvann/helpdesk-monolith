package com.rv.helpdeskmonolith;

import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.Role;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

/** Builds users and tickets with ids for unit tests, without a database. */
public final class TestData {

    public static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 15, 10, 0);

    private static final AtomicLong NEXT_ID = new AtomicLong(1000);

    private TestData() {
    }

    public static User customer(String name) {
        return withId(new User(name, Role.CUSTOMER, null));
    }

    public static User tier1(String name) {
        return withId(new User(name, Role.TIER1, null));
    }

    public static User tier2(String name, Department department) {
        return withId(new User(name, Role.TIER2, department));
    }

    public static User manager(String name) {
        return withId(new User(name, Role.MANAGER, null));
    }

    /** An open, unassigned Tier 1 ticket. */
    public static Ticket ticket(User customer, Category category) {
        return ticket(customer, category, NOW);
    }

    public static Ticket ticket(User customer, Category category, LocalDateTime createdAt) {
        Ticket ticket = new Ticket(customer, "Title", category, "Description",
                TicketStatus.AWAITING_AGENT, SupportLevel.TIER1, createdAt);
        ReflectionTestUtils.setField(ticket, "id", NEXT_ID.incrementAndGet());
        return ticket;
    }

    /** An open, unassigned ticket at the given level and department. */
    public static Ticket ticketAt(User customer, Category category, SupportLevel level, Department department) {
        Ticket ticket = ticket(customer, category);
        ticket.moveTo(level, department);
        return ticket;
    }

    private static User withId(User user) {
        ReflectionTestUtils.setField(user, "id", NEXT_ID.incrementAndGet());
        return user;
    }
}
