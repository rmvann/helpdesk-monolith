package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Tickets waiting on the agent come first (oldest first within each group). */
@Component
@Order(3)
public class AwaitingAgentFirstSort implements TicketSortStrategy {

    @Override
    public String key() {
        return "awaiting-agent";
    }

    @Override
    public String label() {
        return "Awaiting my reply first";
    }

    @Override
    public List<Ticket> apply(List<Ticket> tickets) {
        Comparator<Ticket> awaitingAgentFirst =
                Comparator.comparing(ticket -> ticket.getStatus() != TicketStatus.AWAITING_AGENT);
        return tickets.stream()
                .sorted(awaitingAgentFirst.thenComparing(Ticket::getCreatedAt))
                .toList();
    }
}
