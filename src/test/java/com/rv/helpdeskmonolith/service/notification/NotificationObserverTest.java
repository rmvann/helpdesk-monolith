package com.rv.helpdeskmonolith.service.notification;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationObserverTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationObserver observer;

    private final User alice = TestData.customer("Alice");
    private final User dan = TestData.tier1("Dan");

    @Test
    void agentCommentNotifiesCustomer() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
        ticket.assignTo(dan);

        observer.onCommentAdded(new Comment(ticket, dan, "Hi", TestData.NOW));

        verify(notificationService).notify(eq(alice), eq(ticket), contains("Dan commented"));
    }

    @Test
    void customerCommentNotifiesAssignedAgent() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
        ticket.assignTo(dan);

        observer.onCommentAdded(new Comment(ticket, alice, "Still broken", TestData.NOW));

        verify(notificationService).notify(eq(dan), eq(ticket), contains("Alice commented"));
    }

    @Test
    void customerCommentOnUnassignedTicketNotifiesNobody() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);

        observer.onCommentAdded(new Comment(ticket, alice, "Any news?", TestData.NOW));

        verify(notificationService, never()).notify(any(), any(), any());
    }
}
