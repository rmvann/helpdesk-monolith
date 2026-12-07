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

    public TicketService(TicketRepository ticketRepository, TicketFactory ticketFactory,
                         EscalationHandler escalationChain, TicketSorter ticketSorter) {
        this.ticketRepository = ticketRepository;
        this.ticketFactory = ticketFactory;
        this.escalationChain = escalationChain;
        this.ticketSorter = ticketSorter;
    }

    // ---- UC-2 Create a ticket ----

    public Ticket createTicket(User customer, String title, Category category, String description) {
        requireCustomer(customer);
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
        if (!canView(user, ticket)) {
            throw new NotFoundException("Ticket #" + ticketId + " not found.");
        }
        return ticket;
    }

    /**
     * Customers see their own tickets, Tier 1 sees Tier 1 tickets, Tier 2 sees Tier 2 tickets of the
     * department saved on the ticket, and the Manager sees every ticket.
     */
    public boolean canView(User user, Ticket ticket) {
        return switch (user.getRole()) {
            case CUSTOMER -> ticket.getCustomer().sameAs(user);
            case TIER1 -> ticket.getLevel() == SupportLevel.TIER1;
            case TIER2 -> ticket.getLevel() == SupportLevel.TIER2
                    && ticket.getDepartment() == user.getDepartment();
            case MANAGER -> true;
        };
    }

    @Transactional(readOnly = true)
    public List<Ticket> activeTicketsForCustomer(User customer) {
        requireCustomer(customer);
        return ticketRepository.findByCustomerAndStatusNotOrderByCreatedAtDesc(customer, TicketStatus.CLOSED);
    }

    /**
     * Unassigned open tickets at the agent's level (and, for Tier 2, the agent's department),
     * ordered by the chosen sorting rule.
     */
    @Transactional(readOnly = true)
    public List<Ticket> activeTicketsForAgent(User agent, String sortKey) {
        requireAgent(agent);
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
        requireAgent(agent);
        List<Ticket> tickets = ticketRepository.findByAssignedAgentAndStatusNot(agent, TicketStatus.CLOSED);
        return ticketSorter.sort(tickets, sortKey, TicketListType.ASSIGNED);
    }

    /** Every ticket in the system, for the Manager, ordered by the chosen sorting rule. */
    @Transactional(readOnly = true)
    public List<Ticket> allTicketsForManager(User manager, String sortKey) {
        if (!manager.isManager()) {
            throw new BusinessRuleException("Only the manager can see every ticket.");
        }
        return ticketSorter.sort(ticketRepository.findAllByOrderByCreatedAtAsc(), sortKey, TicketListType.ALL);
    }

    /** The sorting rules the agent may choose from for one of their lists. */
    public List<TicketSortStrategy> sortOptionsFor(User agent, TicketListType list) {
        requireAgent(agent);
        return ticketSorter.strategiesFor(list);
    }

    /** The key of the sort that will actually be used (unknown or unavailable keys fall back to the default). */
    public String selectedSortKey(String sortKey, User agent, TicketListType list) {
        requireAgent(agent);
        return ticketSorter.resolve(sortKey, list).key();
    }

    /** Which buttons the user may use on this ticket's page. */
    public TicketActions actionsFor(Ticket ticket, User user) {
        boolean open = ticket.isOpen();
        boolean owner = user.isCustomer() && ticket.getCustomer().sameAs(user);
        boolean canWork = user.isAgent() && agentCanWorkOn(ticket, user);
        boolean assignedToMe = user.isAgent() && ticket.isAssignedTo(user);
        boolean belowManager = ticket.getLevel() != SupportLevel.MANAGER;
        boolean canRecategorize = user.getRole() == Role.TIER1 || user.getRole() == Role.TIER2;
        return new TicketActions(
                open && (owner || canWork),
                open && owner,
                open && assignedToMe,
                open && assignedToMe,
                open && canWork && belowManager,
                open && canWork && canRecategorize);
    }

    /**
     * An agent may work on a ticket (comment, escalate, change category) if it is at their level and
     * department, and is unassigned or assigned to them.
     */
    public void checkAgentCanWorkOn(Ticket ticket, User agent) {
        requireAgent(agent);
        if (!agentCanWorkOn(ticket, agent)) {
            throw new BusinessRuleException("This ticket is not in your queue.");
        }
    }

    // ---- UC-5 Unassign ----

    public Ticket unassign(Long ticketId, User agent) {
        Ticket ticket = assignedTicket(ticketId, agent);
        ticket.unassign();
        return ticketRepository.save(ticket);
    }

    // ---- UC-6 Escalate (and change category) ----

    public Ticket changeCategory(Long ticketId, User agent, Category category) {
        if (agent.getRole() != Role.TIER1 && agent.getRole() != Role.TIER2) {
            throw new BusinessRuleException("Only Tier 1 and Tier 2 agents can change the category.");
        }
        if (category == null) {
            throw new BusinessRuleException("Category is required.");
        }
        Ticket ticket = getTicketForUser(ticketId, agent);
        checkAgentCanWorkOn(ticket, agent);
        ticket.changeCategory(category);
        return ticketRepository.save(ticket);
    }

    public Ticket escalate(Long ticketId, User agent) {
        requireAgent(agent);
        Ticket ticket = getTicketForUser(ticketId, agent);
        checkAgentCanWorkOn(ticket, agent);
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
        requireCustomer(customer);
        Ticket ticket = getTicketForUser(ticketId, customer);
        ticket.cancel();
        return ticketRepository.save(ticket);
    }

    // ---- helpers ----

    private Ticket assignedTicket(Long ticketId, User agent) {
        requireAgent(agent);
        Ticket ticket = getTicketForUser(ticketId, agent);
        if (!ticket.isAssignedTo(agent)) {
            throw new BusinessRuleException("This ticket is not assigned to you.");
        }
        return ticket;
    }

    private boolean agentCanWorkOn(Ticket ticket, User agent) {
        boolean atMyLevel = ticket.getLevel() == agent.getRole().getSupportLevel();
        boolean inMyDepartment = agent.getRole() != Role.TIER2 || ticket.getDepartment() == agent.getDepartment();
        boolean freeOrMine = ticket.getAssignedAgent() == null || ticket.isAssignedTo(agent);
        return atMyLevel && inMyDepartment && freeOrMine;
    }

    private static void requireCustomer(User user) {
        if (!user.isCustomer()) {
            throw new BusinessRuleException("Only customers can do this.");
        }
    }

    private static void requireAgent(User user) {
        if (!user.isAgent()) {
            throw new BusinessRuleException("Only agents can do this.");
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
