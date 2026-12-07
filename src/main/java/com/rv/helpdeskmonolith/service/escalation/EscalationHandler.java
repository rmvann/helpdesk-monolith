package com.rv.helpdeskmonolith.service.escalation;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Ticket;

// PATTERN: Chain of Responsibility — escalation passes a ticket through ordered levels
// (Tier 1 -> Tier 2 -> Manager); each level's handler has its own rules.
public abstract class EscalationHandler {

    private EscalationHandler next;

    /** Links the next handler and returns it, so a chain can be built as a.linkWith(b).linkWith(c). */
    public EscalationHandler linkWith(EscalationHandler next) {
        this.next = next;
        return next;
    }

    /** Escalates the ticket with the first handler in the chain that handles its level. */
    public void escalate(Ticket ticket) {
        if (handles(ticket)) {
            doEscalate(ticket);
        } else if (next != null) {
            next.escalate(ticket);
        } else {
            throw new BusinessRuleException("No escalation rule for level " + ticket.getLevel() + ".");
        }
    }

    protected abstract boolean handles(Ticket ticket);

    protected abstract void doEscalate(Ticket ticket);
}
