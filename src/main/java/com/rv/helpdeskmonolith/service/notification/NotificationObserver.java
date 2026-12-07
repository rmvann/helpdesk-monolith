package com.rv.helpdeskmonolith.service.notification;

import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.service.NotificationService;
import org.springframework.stereotype.Component;

/** Sends a notification to the other side of the conversation when a comment is added. */
@Component
public class NotificationObserver implements CommentObserver {

    private final NotificationService notificationService;

    public NotificationObserver(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void onCommentAdded(Comment comment) {
        Ticket ticket = comment.getTicket();
        User author = comment.getAuthor();
        String message = author.getName() + " commented on ticket #" + ticket.getId() + ": " + ticket.getTitle();

        if (author.isAgent()) {
            notificationService.notify(ticket.getCustomer(), ticket, message);
        } else if (ticket.getAssignedAgent() != null) {
            notificationService.notify(ticket.getAssignedAgent(), ticket, message);
        }
    }
}
