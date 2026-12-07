package com.rv.helpdeskmonolith.domain.state;

import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;

/** Rules shared by both open states (AWAITING_AGENT and AWAITING_CUSTOMER). */
abstract class OpenTicketState implements TicketState {

    @Override
    public boolean isOpen() {
        return true;
    }

    @Override
    public void onAgentComment(Ticket ticket, User agent) {
        if (ticket.getAssignedAgent() == null) {
            ticket.assignTo(agent);
        }
        ticket.changeStatus(TicketStatus.AWAITING_CUSTOMER);
    }

    @Override
    public void onCustomerComment(Ticket ticket) {
        ticket.changeStatus(TicketStatus.AWAITING_AGENT);
    }

    @Override
    public void close(Ticket ticket) {
        ticket.changeStatus(TicketStatus.CLOSED);
    }

    @Override
    public void cancel(Ticket ticket) {
        ticket.changeStatus(TicketStatus.CLOSED);
    }

    @Override
    public void escalate(Ticket ticket, SupportLevel newLevel, Department newDepartment) {
        ticket.moveTo(newLevel, newDepartment);
        ticket.removeAgent();
        ticket.changeStatus(TicketStatus.AWAITING_AGENT);
    }

    @Override
    public void changeCategory(Ticket ticket, Category newCategory) {
        ticket.setCategory(newCategory);
    }

    @Override
    public void unassign(Ticket ticket) {
        ticket.removeAgent();
    }
}
