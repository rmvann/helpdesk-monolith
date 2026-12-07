package com.rv.helpdeskmonolith.service.command;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Remembers executed comment commands per ticket, newest on top. Kept in memory like the database. */
@Component
public class CommandHistory {

    private final Map<Long, Deque<CommentCommand>> byTicket = new HashMap<>();

    public synchronized void push(Long ticketId, CommentCommand command) {
        byTicket.computeIfAbsent(ticketId, id -> new ArrayDeque<>()).push(command);
    }

    public synchronized Optional<CommentCommand> peek(Long ticketId) {
        Deque<CommentCommand> commands = byTicket.get(ticketId);
        return commands == null ? Optional.empty() : Optional.ofNullable(commands.peek());
    }

    public synchronized void pop(Long ticketId) {
        Deque<CommentCommand> commands = byTicket.get(ticketId);
        if (commands != null) {
            commands.poll();
        }
    }

    public synchronized void clear() {
        byTicket.clear();
    }
}
