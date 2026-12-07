package com.rv.helpdeskmonolith.domain.state;

import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;

// PATTERN: State — each ticket status allows different actions; each status's rules live in one class
// instead of repeated if/else checks on the status.
public interface TicketState {

    TicketStatus status();

    /** Open tickets can be commented on, escalated, closed and cancelled. */
    boolean isOpen();

    /** An agent commented: claim the ticket if unassigned and wait for the customer. */
    void onAgentComment(Ticket ticket, User agent);

    /** The customer commented: hand the ticket back to the agent. */
    void onCustomerComment(Ticket ticket);

    /** An agent closes the ticket. */
    void close(Ticket ticket);

    /** The customer cancels the ticket. */
    void cancel(Ticket ticket);

    /** Move the ticket to a higher support level. */
    void escalate(Ticket ticket, SupportLevel newLevel, Department newDepartment);

    void changeCategory(Ticket ticket, Category newCategory);

    /** The assigned agent gives the ticket back to the active list. */
    void unassign(Ticket ticket);
}
