package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Role;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.service.escalation.EscalationHandler;
import com.rv.helpdeskmonolith.service.sorting.TicketListType;
import com.rv.helpdeskmonolith.service.sorting.TicketSortStrategy;
import com.rv.helpdeskmonolith.service.sorting.TicketSorter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Ticket use cases: create (UC-2), view (UC-3), unassign (UC-5), escalate (UC-6), close (UC-7), cancel (UC-8).
 */
@Service
@Transactional
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketFactory ticketFactory;
    private final EscalationHandler escalationChain;
    private final TicketSorter ticketSorter;
    private final TicketAccessPolicy accessPolicy;

    public TicketService(TicketRepository ticketRepository, TicketFactory ticketFactory,
                         EscalationHandler escalationChain, TicketSorter ticketSorter,
                         TicketAccessPolicy accessPolicy) {
        this.ticketRepository = ticketRepository;
        this.ticketFactory = ticketFactory;
        this.escalationChain = escalationChain;
        this.ticketSorter = ticketSorter;
        this.accessPolicy = accessPolicy;
    }

    // ---- UC-2 Create a ticket ----

    public Ticket createTicket(User customer, String title, Category category, String description) {
        accessPolicy.requireCustomer(customer);
        if (isBlank(title)) {
            throw new BusinessRuleException("Title is required.");
        }
        if (category == null) {
            throw new BusinessRuleException("Category is required.");
        }
        if (isBlank(description)) {
            throw new BusinessRuleException("Description is required.");
        }
        return ticketRepository.save(ticketFactory.create(customer, title, category, description));
    }

    // ---- UC-3 View tickets ----

    /** Loads a ticket, or reports it as not found if the user may not see it. */
    @Transactional(readOnly = true)
    public Ticket getTicketForUser(Long ticketId, User user) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket #" + ticketId + " not found."));
        accessPolicy.requireViewable(user, ticket);
        return ticket;
    }

    @Transactional(readOnly = true)
    public List<Ticket> activeTicketsForCustomer(User customer) {
        accessPolicy.requireCustomer(customer);
        return ticketRepository.findByCustomerAndStatusNotOrderByCreatedAtDesc(customer, TicketStatus.CLOSED);
    }

    /**
     * Unassigned open tickets at the agent's level (and, for Tier 2, the agent's department),
     * ordered by the chosen sorting rule.
     */
    @Transactional(readOnly = true)
    public List<Ticket> activeTicketsForAgent(User agent, String sortKey) {
        accessPolicy.requireAgent(agent);
        SupportLevel level = agent.getRole().getSupportLevel();
        List<Ticket> tickets;
        if (agent.getRole() == Role.TIER2) {
            tickets = ticketRepository.findByLevelAndDepartmentAndAssignedAgentIsNullAndStatusNotOrderByCreatedAtAsc(
                    level, agent.getDepartment(), TicketStatus.CLOSED);
        } else {
            tickets = ticketRepository.findByLevelAndAssignedAgentIsNullAndStatusNotOrderByCreatedAtAsc(
                    level, TicketStatus.CLOSED);
        }
        return ticketSorter.sort(tickets, sortKey, TicketListType.ACTIVE);
    }

    /** Open tickets assigned to the agent, ordered by the chosen sorting rule. */
    @Transactional(readOnly = true)
    public List<Ticket> assignedTicketsForAgent(User agent, String sortKey) {
        accessPolicy.requireAgent(agent);
        List<Ticket> tickets = ticketRepository.findByAssignedAgentAndStatusNot(agent, TicketStatus.CLOSED);
        return ticketSorter.sort(tickets, sortKey, TicketListType.ASSIGNED);
    }

    /** Every ticket in the system, for the Manager, ordered by the chosen sorting rule. */
    @Transactional(readOnly = true)
    public List<Ticket> allTicketsForManager(User manager, String sortKey) {
        accessPolicy.requireManager(manager);
        return ticketSorter.sort(ticketRepository.findAllByOrderByCreatedAtAsc(), sortKey, TicketListType.ALL);
    }

    /** The sorting rules the agent may choose from for one of their lists. */
    public List<TicketSortStrategy> sortOptionsFor(User agent, TicketListType list) {
        accessPolicy.requireAgent(agent);
        return ticketSorter.strategiesFor(list);
    }

    /** The key of the sort that will actually be used (unknown or unavailable keys fall back to the default). */
    public String selectedSortKey(String sortKey, User agent, TicketListType list) {
        accessPolicy.requireAgent(agent);
        return ticketSorter.resolve(sortKey, list).key();
    }

    /** Which buttons the user may use on this ticket's page. */
    public TicketActions actionsFor(Ticket ticket, User user) {
        return new TicketActions(
                accessPolicy.canComment(user, ticket),
                accessPolicy.canCancel(user, ticket),
                accessPolicy.canClose(user, ticket),
                accessPolicy.canUnassign(user, ticket),
                accessPolicy.canEscalate(user, ticket),
                accessPolicy.canChangeCategory(user, ticket));
    }

    // ---- UC-5 Unassign ----

    public Ticket unassign(Long ticketId, User agent) {
        Ticket ticket = assignedTicket(ticketId, agent);
        ticket.unassign();
        return ticketRepository.save(ticket);
    }

    // ---- UC-6 Escalate (and change category) ----

    public Ticket changeCategory(Long ticketId, User agent, Category category) {
        accessPolicy.requireRecategorizer(agent);
        if (category == null) {
            throw new BusinessRuleException("Category is required.");
        }
        Ticket ticket = getTicketForUser(ticketId, agent);
        accessPolicy.requireWorkable(agent, ticket);
        ticket.changeCategory(category);
        return ticketRepository.save(ticket);
    }

    public Ticket escalate(Long ticketId, User agent) {
        accessPolicy.requireAgent(agent);
        Ticket ticket = getTicketForUser(ticketId, agent);
        accessPolicy.requireWorkable(agent, ticket);
        escalationChain.escalate(ticket);
        return ticketRepository.save(ticket);
    }

    // ---- UC-7 Close ----

    public Ticket close(Long ticketId, User agent) {
        Ticket ticket = assignedTicket(ticketId, agent);
        ticket.close();
        return ticketRepository.save(ticket);
    }

    // ---- UC-8 Cancel ----

    public Ticket cancel(Long ticketId, User customer) {
        accessPolicy.requireCustomer(customer);
        Ticket ticket = getTicketForUser(ticketId, customer);
        ticket.cancel();
        return ticketRepository.save(ticket);
    }

    // ---- helpers ----

    private Ticket assignedTicket(Long ticketId, User agent) {
        accessPolicy.requireAgent(agent);
        Ticket ticket = getTicketForUser(ticketId, agent);
        accessPolicy.requireAssigned(agent, ticket);
        return ticket;
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
