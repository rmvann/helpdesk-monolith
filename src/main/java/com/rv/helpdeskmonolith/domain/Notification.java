package com.rv.helpdeskmonolith.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

/** A message for one user about one ticket, shown under the bell icon. */
@Entity
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String message;

    @Column(name = "is_read")
    private boolean read;

    private LocalDateTime createdAt;

    @ManyToOne(optional = false)
    private User recipient;

    @ManyToOne(optional = false)
    private Ticket ticket;

    protected Notification() {
        // for JPA
    }

    public Notification(User recipient, Ticket ticket, String message, LocalDateTime createdAt) {
        this.recipient = recipient;
        this.ticket = ticket;
        this.message = message;
        this.createdAt = createdAt;
    }

    public void markRead() {
        this.read = true;
    }

    public Long getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRead() {
        return read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public User getRecipient() {
        return recipient;
    }

    public Ticket getTicket() {
        return ticket;
    }
}
