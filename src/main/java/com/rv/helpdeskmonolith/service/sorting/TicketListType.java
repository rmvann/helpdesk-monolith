package com.rv.helpdeskmonolith.service.sorting;

/** The ticket lists on an agent's home page. A sorting rule may only make sense for some of them. */
public enum TicketListType {
    /** Unassigned tickets in the agent's queue. */
    ACTIVE,
    /** Tickets assigned to the agent ("My tickets"). */
    ASSIGNED,
    /** Every ticket (Manager only). */
    ALL
}
