package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

// PATTERN: Factory — every new ticket is created with the same correct starting values in one place
@Component
public class TicketFactory {

    private final Clock clock;

    public TicketFactory(Clock clock) {
        this.clock = clock;
    }

    /** A new ticket waits for an agent at Tier 1, with no agent and no department. */
    public Ticket create(User customer, String title, Category category, String description) {
        return createAt(customer, title, category, description, LocalDateTime.now(clock));
    }

    /** Same as {@link #create}, with an explicit creation time (used for sample data). */
    public Ticket createAt(User customer, String title, Category category, String description,
                           LocalDateTime createdAt) {
        return new Ticket(customer, title.trim(), category, description.trim(),
                TicketStatus.AWAITING_AGENT, SupportLevel.TIER1, createdAt);
    }
}
