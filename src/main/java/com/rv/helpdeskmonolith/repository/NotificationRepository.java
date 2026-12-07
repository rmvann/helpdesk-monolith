package com.rv.helpdeskmonolith.repository;

import com.rv.helpdeskmonolith.domain.Notification;
import com.rv.helpdeskmonolith.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// PATTERN: Repository — keeps database code out of business logic and allows mocking in tests
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientOrderByCreatedAtDescIdDesc(User recipient);

    long countByRecipientAndReadFalse(User recipient);
}
