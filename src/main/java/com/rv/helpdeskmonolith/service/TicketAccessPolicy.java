package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Role;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Every rule about who may see or act on a ticket, in one place.
 * The {@code can*} methods answer yes/no (used for the buttons on the ticket page);
 * the {@code require*} methods throw the exception the services report to the user.
 */
@Component
public class TicketAccessPolicy {

    /** How long an agent has to undo their comment (UC-9). */
    public static final Duration UNDO_WINDOW = Duration.ofMinutes(1);

    private final Clock clock;

    public TicketAccessPolicy(Clock clock) {
        this.clock = clock;
    }

    // ---- yes/no checks ----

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

    /**
     * An agent may work on a ticket (comment, escalate, change category) if it is at their level and
     * department, and is unassigned or assigned to them.
     */
    public boolean canWorkOn(User user, Ticket ticket) {
        if (!user.isAgent()) {
            return false;
        }
        boolean atMyLevel = ticket.getLevel() == user.getRole().getSupportLevel();
        boolean inMyDepartment = user.getRole() != Role.TIER2 || ticket.getDepartment() == user.getDepartment();
        boolean freeOrMine = ticket.getAssignedAgent() == null || ticket.isAssignedTo(user);
        return atMyLevel && inMyDepartment && freeOrMine;
    }

    public boolean canComment(User user, Ticket ticket) {
        return ticket.isOpen() && (isOwner(user, ticket) || canWorkOn(user, ticket));
    }

    public boolean canCancel(User user, Ticket ticket) {
        return ticket.isOpen() && isOwner(user, ticket);
    }

    public boolean canClose(User user, Ticket ticket) {
        return ticket.isOpen() && isAssignedAgent(user, ticket);
    }

    public boolean canUnassign(User user, Ticket ticket) {
        return ticket.isOpen() && isAssignedAgent(user, ticket);
    }

    public boolean canEscalate(User user, Ticket ticket) {
        return ticket.isOpen() && canWorkOn(user, ticket) && ticket.getLevel() != SupportLevel.MANAGER;
    }

    public boolean canChangeCategory(User user, Ticket ticket) {
        return ticket.isOpen() && isRecategorizer(user) && canWorkOn(user, ticket);
    }

    /**
     * An agent may undo their last comment if it is still the latest comment on the ticket (no one has
     * replied since), it is under 1 minute old and the ticket is open.
     *
     * @param lastCommandComment the comment of the newest command in the history, or null if there is none
     * @param latestComment      the newest comment saved on the ticket, or null if there is none
     */
    public boolean canUndo(User user, Ticket ticket, Comment lastCommandComment, Comment latestComment) {
        if (!user.isAgent() || !ticket.isOpen() || lastCommandComment == null || latestComment == null) {
            return false;
        }
        boolean stillLatest = lastCommandComment.getId().equals(latestComment.getId());
        boolean mine = lastCommandComment.getAuthor().sameAs(user);
        boolean inTime = Duration.between(lastCommandComment.getCreatedAt(), LocalDateTime.now(clock))
                .compareTo(UNDO_WINDOW) < 0;
        return stillLatest && mine && inTime;
    }

    // ---- checks that throw ----

    /** Reports the ticket as not found if the user may not see it. */
    public void requireViewable(User user, Ticket ticket) {
        if (!canView(user, ticket)) {
            throw new NotFoundException("Ticket #" + ticket.getId() + " not found.");
        }
    }

    public void requireCustomer(User user) {
        if (!user.isCustomer()) {
            throw new BusinessRuleException("Only customers can do this.");
        }
    }

    public void requireAgent(User user) {
        requireAgent(user, "Only agents can do this.");
    }

    public void requireAgent(User user, String message) {
        if (!user.isAgent()) {
            throw new BusinessRuleException(message);
        }
    }

    public void requireManager(User user) {
        if (!user.isManager()) {
            throw new BusinessRuleException("Only the manager can see every ticket.");
        }
    }

    public void requireRecategorizer(User user) {
        if (!isRecategorizer(user)) {
            throw new BusinessRuleException("Only Tier 1 and Tier 2 agents can change the category.");
        }
    }

    public void requireWorkable(User user, Ticket ticket) {
        requireAgent(user);
        if (!canWorkOn(user, ticket)) {
            throw new BusinessRuleException("This ticket is not in your queue.");
        }
    }

    public void requireAssigned(User user, Ticket ticket) {
        if (!ticket.isAssignedTo(user)) {
            throw new BusinessRuleException("This ticket is not assigned to you.");
        }
    }

    // ---- helpers ----

    private static boolean isOwner(User user, Ticket ticket) {
        return user.isCustomer() && ticket.getCustomer().sameAs(user);
    }

    private static boolean isAssignedAgent(User user, Ticket ticket) {
        return user.isAgent() && ticket.isAssignedTo(user);
    }

    private static boolean isRecategorizer(User user) {
        return user.getRole() == Role.TIER1 || user.getRole() == Role.TIER2;
    }
}
