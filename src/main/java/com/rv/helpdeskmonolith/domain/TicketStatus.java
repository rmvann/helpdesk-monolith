package com.rv.helpdeskmonolith.domain;

import com.rv.helpdeskmonolith.domain.state.AwaitingAgentState;
import com.rv.helpdeskmonolith.domain.state.AwaitingCustomerState;
import com.rv.helpdeskmonolith.domain.state.ClosedState;
import com.rv.helpdeskmonolith.domain.state.TicketState;

/** The status stored in the database. Each status has one shared {@link TicketState} holding its rules. */
public enum TicketStatus {
    AWAITING_AGENT("Awaiting agent"),
    AWAITING_CUSTOMER("Awaiting customer"),
    CLOSED("Closed");

    private final String label;

    TicketStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public TicketState state() {
        return switch (this) {
            case AWAITING_AGENT -> AwaitingAgentState.INSTANCE;
            case AWAITING_CUSTOMER -> AwaitingCustomerState.INSTANCE;
            case CLOSED -> ClosedState.INSTANCE;
        };
    }
}
