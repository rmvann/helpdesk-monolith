package com.rv.helpdeskmonolith.service.escalation;

import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;

/** Tier 2 -> Manager. The saved department is kept for reference. */
public class Tier2EscalationHandler extends EscalationHandler {

    @Override
    protected boolean handles(Ticket ticket) {
        return ticket.getLevel() == SupportLevel.TIER2;
    }

    @Override
    protected void doEscalate(Ticket ticket) {
        ticket.escalate(SupportLevel.MANAGER, ticket.getDepartment());
    }
}
