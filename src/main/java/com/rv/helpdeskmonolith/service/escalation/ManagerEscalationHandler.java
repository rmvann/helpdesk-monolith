package com.rv.helpdeskmonolith.service.escalation;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;

/** The Manager is the last level, so escalation is rejected. */
public class ManagerEscalationHandler extends EscalationHandler {

    @Override
    protected boolean handles(Ticket ticket) {
        return ticket.getLevel() == SupportLevel.MANAGER;
    }

    @Override
    protected void doEscalate(Ticket ticket) {
        throw new BusinessRuleException("Ticket is already at the highest level.");
    }
}
