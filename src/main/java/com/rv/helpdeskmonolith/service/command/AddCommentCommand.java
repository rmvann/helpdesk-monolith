package com.rv.helpdeskmonolith.service.command;

import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;

import java.time.LocalDateTime;

/** Adds a comment and remembers the ticket's status and agent from before, so it can be undone. */
public class AddCommentCommand implements CommentCommand {

    private final User author;
    private final String text;
    private final LocalDateTime createdAt;

    private TicketStatus previousStatus;
    private User previousAgent;
    private Comment comment;

    public AddCommentCommand(User author, String text, LocalDateTime createdAt) {
        this.author = author;
        this.text = text;
        this.createdAt = createdAt;
    }

    @Override
    public Comment execute(Ticket ticket) {
        previousStatus = ticket.getStatus();
        previousAgent = ticket.getAssignedAgent();
        if (author.isAgent()) {
            ticket.agentCommented(author);
        } else {
            ticket.customerCommented();
        }
        comment = new Comment(ticket, author, text, createdAt);
        return comment;
    }

    @Override
    public void undo(Ticket ticket) {
        if (comment == null) {
            throw new IllegalStateException("Command was never executed.");
        }
        ticket.restore(previousStatus, previousAgent);
    }

    @Override
    public Comment comment() {
        return comment;
    }

    /** True if this comment claimed an unassigned ticket. */
    public boolean claimedTicket() {
        return comment != null && previousAgent == null && author.isAgent();
    }
}
