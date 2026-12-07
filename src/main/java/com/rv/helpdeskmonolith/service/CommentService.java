package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.CommentRepository;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.service.command.AddCommentCommand;
import com.rv.helpdeskmonolith.service.command.CommandHistory;
import com.rv.helpdeskmonolith.service.command.CommentCommand;
import com.rv.helpdeskmonolith.service.notification.CommentObserver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Comment use cases: comment on a ticket (UC-4) and undo a comment (UC-9). */
@Service
@Transactional
public class CommentService {

    static final Duration UNDO_WINDOW = Duration.ofMinutes(1);

    private final TicketService ticketService;
    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final CommandHistory commandHistory;
    private final List<CommentObserver> observers;
    private final Clock clock;

    public CommentService(TicketService ticketService, TicketRepository ticketRepository,
                          CommentRepository commentRepository, CommandHistory commandHistory,
                          List<CommentObserver> observers, Clock clock) {
        this.ticketService = ticketService;
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.commandHistory = commandHistory;
        this.observers = List.copyOf(observers);
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Comment> commentsFor(Ticket ticket) {
        return commentRepository.findByTicketOrderByCreatedAtAscIdAsc(ticket);
    }

    /**
     * Adds a comment. An agent's comment claims an unassigned ticket and waits for the customer;
     * a customer's comment hands the ticket back to the agent. Observers are then told about it.
     */
    public Comment addComment(Long ticketId, User author, String text) {
        if (text == null || text.isBlank()) {
            throw new BusinessRuleException("Comment cannot be empty.");
        }
        Ticket ticket = ticketService.getTicketForUser(ticketId, author);
        if (author.isAgent()) {
            ticketService.checkAgentCanWorkOn(ticket, author);
        }

        CommentCommand command = new AddCommentCommand(author, text.trim(), LocalDateTime.now(clock));
        Comment comment = command.execute(ticket);
        ticketRepository.save(ticket);
        commentRepository.save(comment);
        commandHistory.push(ticket.getId(), command);

        observers.forEach(observer -> observer.onCommentAdded(comment));
        return comment;
    }

    /** True if the agent's last comment on this ticket can still be undone. */
    @Transactional(readOnly = true)
    public boolean canUndo(Ticket ticket, User user) {
        return findUndoableCommand(ticket, user).isPresent();
    }

    /** Removes the agent's last comment and restores the ticket's previous status and agent. */
    public Ticket undoLastComment(Long ticketId, User agent) {
        if (!agent.isAgent()) {
            throw new BusinessRuleException("Only agents can undo comments.");
        }
        Ticket ticket = ticketService.getTicketForUser(ticketId, agent);
        CommentCommand command = findUndoableCommand(ticket, agent)
                .orElseThrow(() -> new BusinessRuleException("Undo is no longer available."));

        command.undo(ticket);
        commentRepository.deleteById(command.comment().getId());
        commandHistory.pop(ticket.getId());
        return ticketRepository.save(ticket);
    }

    /**
     * The newest command on the ticket, if it is this agent's comment, it is still the latest comment
     * (no one has replied since), it is under 1 minute old and the ticket is open.
     */
    private Optional<CommentCommand> findUndoableCommand(Ticket ticket, User user) {
        if (!user.isAgent() || !ticket.isOpen()) {
            return Optional.empty();
        }
        Optional<Comment> latest = commentRepository.findFirstByTicketOrderByCreatedAtDescIdDesc(ticket);
        LocalDateTime now = LocalDateTime.now(clock);
        return commandHistory.peek(ticket.getId())
                .filter(command -> latest.isPresent()
                        && command.comment().getId().equals(latest.get().getId()))
                .filter(command -> command.comment().getAuthor().sameAs(user))
                .filter(command -> Duration.between(command.comment().getCreatedAt(), now)
                        .compareTo(UNDO_WINDOW) < 0);
    }
}
