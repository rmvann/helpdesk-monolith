package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.domain.Ticket;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Newest tickets first. */
@Component
@Order(2)
public class NewestFirstSort implements TicketSortStrategy {

    @Override
    public String key() {
        return "newest";
    }

    @Override
    public String label() {
        return "Newest first";
    }

    @Override
    public List<Ticket> apply(List<Ticket> tickets) {
        return tickets.stream()
                .sorted(Comparator.comparing(Ticket::getCreatedAt).reversed())
                .toList();
    }
}
