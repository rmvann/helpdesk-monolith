package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.domain.Notification;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Notifications shown under the bell icon (UC-10). */
@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    public Notification notify(User recipient, Ticket ticket, String message) {
        if (recipient == null || ticket == null) {
            throw new IllegalArgumentException("A notification needs a recipient and a ticket.");
        }
        return notificationRepository.save(new Notification(recipient, ticket, message, LocalDateTime.now(clock)));
    }

    /** All of the user's notifications, newest first. */
    @Transactional(readOnly = true)
    public List<Notification> notificationsFor(User user) {
        return notificationRepository.findByRecipientOrderByCreatedAtDescIdDesc(user);
    }

    @Transactional(readOnly = true)
    public long unreadCount(User user) {
        return notificationRepository.countByRecipientAndReadFalse(user);
    }

    /** Marks the notification as read and returns the id of the ticket it refers to. */
    public Long openNotification(Long notificationId, User user) {
        Notification notification = notificationRepository.findById(notificationId)
                .filter(found -> found.getRecipient().sameAs(user))
                .orElseThrow(() -> new NotFoundException("Notification " + notificationId + " not found."));
        notification.markRead();
        notificationRepository.save(notification);
        return notification.getTicket().getId();
    }
}
