package com.rv.helpdeskmonolith.service.command;

import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;

// PATTERN: Command — each comment is an object that knows how to apply itself to a ticket and how to
// undo itself, including the status change and claim it caused.
public interface CommentCommand {

    /** Applies the comment to the ticket and returns the new (not yet saved) comment. */
    Comment execute(Ticket ticket);

    /** Reverses what {@link #execute} changed on the ticket. */
    void undo(Ticket ticket);

    /** The comment created by {@link #execute}, or null before it ran. */
    Comment comment();
}
