package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.domain.Ticket;

import java.util.List;

// PATTERN: Strategy — ticket list sorting rules are interchangeable and new ones can be added
// as a new class without changing existing code.
public interface TicketSortStrategy {

    /** Value used in the URL, e.g. "oldest". */
    String key();

    /** Text shown in the sort dropdown. */
    String label();

    /** Returns a new list in this strategy's order (some strategies also filter). */
    List<Ticket> apply(List<Ticket> tickets);

    /** True if this strategy makes sense for the given list. By default it applies to every list. */
    default boolean appliesTo(TicketListType list) {
        return true;
    }
}
