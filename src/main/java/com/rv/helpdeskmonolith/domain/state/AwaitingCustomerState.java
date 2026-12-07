package com.rv.helpdeskmonolith.domain.state;

import com.rv.helpdeskmonolith.domain.TicketStatus;

/** The ticket is open and waiting for the customer to reply. */
// PATTERN: Singleton — states hold no data, so one shared instance serves every ticket
public final class AwaitingCustomerState extends OpenTicketState {

    public static final AwaitingCustomerState INSTANCE = new AwaitingCustomerState();

    private AwaitingCustomerState() {
    }

    @Override
    public TicketStatus status() {
        return TicketStatus.AWAITING_CUSTOMER;
    }
}
