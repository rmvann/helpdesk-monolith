package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Notification;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    private final User alice = TestData.customer("Alice");
    private final User bob = TestData.customer("Bob");
    private final Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TestData.NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        notificationService = new NotificationService(notificationRepository, clock);
    }

    @Test
    void notifySavesUnreadNotification() {
        when(notificationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Notification notification = notificationService.notify(alice, ticket, "Dan commented");

        assertThat(notification.getRecipient()).isEqualTo(alice);
        assertThat(notification.getTicket()).isEqualTo(ticket);
        assertThat(notification.getMessage()).isEqualTo("Dan commented");
        assertThat(notification.isRead()).isFalse();
        assertThat(notification.getCreatedAt()).isEqualTo(TestData.NOW);
    }

    @Test
    void notifyWithoutRecipientFails() {
        assertThatThrownBy(() -> notificationService.notify(null, ticket, "x"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void notificationsForReturnsUsersNotifications() {
        Notification n = new Notification(alice, ticket, "m", TestData.NOW);
        when(notificationRepository.findByRecipientOrderByCreatedAtDescIdDesc(alice)).thenReturn(List.of(n));

        assertThat(notificationService.notificationsFor(alice)).containsExactly(n);
    }

    @Test
    void notificationsForReturnsEmptyListWhenNone() {
        when(notificationRepository.findByRecipientOrderByCreatedAtDescIdDesc(bob)).thenReturn(List.of());

        assertThat(notificationService.notificationsFor(bob)).isEmpty();
    }

    @Test
    void unreadCountComesFromRepository() {
        when(notificationRepository.countByRecipientAndReadFalse(alice)).thenReturn(2L);

        assertThat(notificationService.unreadCount(alice)).isEqualTo(2L);
    }

    @Test
    void unreadCountIsZeroWithoutNotifications() {
        when(notificationRepository.countByRecipientAndReadFalse(bob)).thenReturn(0L);

        assertThat(notificationService.unreadCount(bob)).isZero();
    }

    @Test
    void openNotificationMarksReadAndReturnsTicketId() {
        Notification n = new Notification(alice, ticket, "m", TestData.NOW);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(n));

        Long ticketId = notificationService.openNotification(5L, alice);

        assertThat(ticketId).isEqualTo(ticket.getId());
        assertThat(n.isRead()).isTrue();
        verify(notificationRepository).save(n);
    }

    @Test
    void openNotificationOfAnotherUserFails() {
        Notification n = new Notification(alice, ticket, "m", TestData.NOW);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(n));

        assertThatThrownBy(() -> notificationService.openNotification(5L, bob))
                .isInstanceOf(NotFoundException.class);
        assertThat(n.isRead()).isFalse();
    }
}
