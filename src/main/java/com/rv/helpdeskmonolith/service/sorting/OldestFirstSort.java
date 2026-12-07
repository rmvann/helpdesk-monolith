package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.domain.Ticket;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Oldest tickets first, so long-waiting customers are helped first. */
@Component
@Order(1)
public class OldestFirstSort implements TicketSortStrategy {

    @Override
    public String key() {
        return "oldest";
    }

    @Override
    public String label() {
        return "Oldest first";
    }

    @Override
    public List<Ticket> apply(List<Ticket> tickets) {
        return tickets.stream()
                .sorted(Comparator.comparing(Ticket::getCreatedAt))
                .toList();
    }
}
