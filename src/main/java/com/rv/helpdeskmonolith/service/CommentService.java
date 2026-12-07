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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Comment use cases: comment on a ticket (UC-4) and undo a comment (UC-9). */
@Service
@Transactional
public class CommentService {

    private final TicketService ticketService;
    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final CommandHistory commandHistory;
    private final List<CommentObserver> observers;
    private final TicketAccessPolicy accessPolicy;
    private final Clock clock;

    public CommentService(TicketService ticketService, TicketRepository ticketRepository,
                          CommentRepository commentRepository, CommandHistory commandHistory,
                          List<CommentObserver> observers, TicketAccessPolicy accessPolicy, Clock clock) {
        this.ticketService = ticketService;
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.commandHistory = commandHistory;
        this.observers = List.copyOf(observers);
        this.accessPolicy = accessPolicy;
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
            accessPolicy.requireWorkable(author, ticket);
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
        accessPolicy.requireAgent(agent, "Only agents can undo comments.");
        Ticket ticket = ticketService.getTicketForUser(ticketId, agent);
        CommentCommand command = findUndoableCommand(ticket, agent)
                .orElseThrow(() -> new BusinessRuleException("Undo is no longer available."));

        command.undo(ticket);
        commentRepository.deleteById(command.comment().getId());
        commandHistory.pop(ticket.getId());
        return ticketRepository.save(ticket);
    }

    /** The newest command on the ticket, if the access policy says this user may still undo it. */
    private Optional<CommentCommand> findUndoableCommand(Ticket ticket, User user) {
        Comment latest = commentRepository.findFirstByTicketOrderByCreatedAtDescIdDesc(ticket).orElse(null);
        return commandHistory.peek(ticket.getId())
                .filter(command -> accessPolicy.canUndo(user, ticket, command.comment(), latest));
    }
}
