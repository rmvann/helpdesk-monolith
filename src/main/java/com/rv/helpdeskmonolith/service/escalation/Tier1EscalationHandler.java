package com.rv.helpdeskmonolith.service.escalation;

import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;

/** Tier 1 -> Tier 2: the ticket's category decides the department, which is saved on the ticket. */
public class Tier1EscalationHandler extends EscalationHandler {

    @Override
    protected boolean handles(Ticket ticket) {
        return ticket.getLevel() == SupportLevel.TIER1;
    }

    @Override
    protected void doEscalate(Ticket ticket) {
        ticket.escalate(SupportLevel.TIER2, ticket.getCategory().getDepartment());
    }
}
