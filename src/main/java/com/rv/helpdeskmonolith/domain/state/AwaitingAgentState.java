package com.rv.helpdeskmonolith.domain.state;

import com.rv.helpdeskmonolith.domain.TicketStatus;

/** The ticket is open and waiting for an agent to reply. */
// PATTERN: Singleton — states hold no data, so one shared instance serves every ticket
public final class AwaitingAgentState extends OpenTicketState {

    public static final AwaitingAgentState INSTANCE = new AwaitingAgentState();

    private AwaitingAgentState() {
    }

    @Override
    public TicketStatus status() {
        return TicketStatus.AWAITING_AGENT;
    }
}
