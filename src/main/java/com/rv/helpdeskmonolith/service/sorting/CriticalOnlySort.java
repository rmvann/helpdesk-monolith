package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Manager only: shows just critical tickets (those escalated to the Manager level), oldest first. */
@Component
@Order(4)
public class CriticalOnlySort implements TicketSortStrategy {

    @Override
    public String key() {
        return "critical";
    }

    @Override
    public String label() {
        return "Critical only";
    }

    @Override
    public List<Ticket> apply(List<Ticket> tickets) {
        return tickets.stream()
                .filter(ticket -> ticket.getLevel() == SupportLevel.MANAGER)
                .sorted(Comparator.comparing(Ticket::getCreatedAt))
                .toList();
    }

    @Override
    public boolean managerOnly() {
        return true;
    }
}
