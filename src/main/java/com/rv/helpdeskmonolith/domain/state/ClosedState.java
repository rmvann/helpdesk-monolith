package com.rv.helpdeskmonolith.domain.state;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;

/** A closed ticket is final: every action is rejected. */
// PATTERN: Singleton — states hold no data, so one shared instance serves every ticket
public final class ClosedState implements TicketState {

    public static final ClosedState INSTANCE = new ClosedState();

    private ClosedState() {
    }

    @Override
    public TicketStatus status() {
        return TicketStatus.CLOSED;
    }

    @Override
    public boolean isOpen() {
        return false;
    }

    @Override
    public void onAgentComment(Ticket ticket, User agent) {
        throw closed();
    }

    @Override
    public void onCustomerComment(Ticket ticket) {
        throw closed();
    }

    @Override
    public void close(Ticket ticket) {
        throw closed();
    }

    @Override
    public void cancel(Ticket ticket) {
        throw closed();
    }

    @Override
    public void escalate(Ticket ticket, SupportLevel newLevel, Department newDepartment) {
        throw closed();
    }

    @Override
    public void changeCategory(Ticket ticket, Category newCategory) {
        throw closed();
    }

    @Override
    public void unassign(Ticket ticket) {
        throw closed();
    }

    private BusinessRuleException closed() {
        return new BusinessRuleException("Ticket is closed.");
    }
}
