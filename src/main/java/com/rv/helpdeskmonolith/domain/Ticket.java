package com.rv.helpdeskmonolith.domain;

import com.rv.helpdeskmonolith.domain.state.TicketState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

/**
 * A support ticket. Actions that depend on the status are passed to the current {@link TicketState}.
 */
@Entity
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    private Category category;

    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    private SupportLevel level;

    /** Saved when the ticket is escalated to Tier 2; decides which Tier 2 department sees it. */
    @Enumerated(EnumType.STRING)
    private Department department;

    private LocalDateTime createdAt;

    @ManyToOne(optional = false)
    private User customer;

    @ManyToOne
    private User assignedAgent;

    protected Ticket() {
        // for JPA
    }

    /** Use {@code TicketFactory} to create new tickets with the correct starting values. */
    public Ticket(User customer, String title, Category category, String description,
                  TicketStatus status, SupportLevel level, LocalDateTime createdAt) {
        this.customer = customer;
        this.title = title;
        this.category = category;
        this.description = description;
        this.status = status;
        this.level = level;
        this.createdAt = createdAt;
    }

    // ---- actions, passed to the current state ----

    private TicketState state() {
        return status.state();
    }

    public boolean isOpen() {
        return state().isOpen();
    }

    public void agentCommented(User agent) {
        state().onAgentComment(this, agent);
    }

    public void customerCommented() {
        state().onCustomerComment(this);
    }

    public void close() {
        state().close(this);
    }

    public void cancel() {
        state().cancel(this);
    }

    public void escalate(SupportLevel newLevel, Department newDepartment) {
        state().escalate(this, newLevel, newDepartment);
    }

    public void changeCategory(Category newCategory) {
        state().changeCategory(this, newCategory);
    }

    public void unassign() {
        state().unassign(this);
    }

    // ---- low-level changes used by the state classes and by undo ----

    public void changeStatus(TicketStatus newStatus) {
        this.status = newStatus;
    }

    public void assignTo(User agent) {
        this.assignedAgent = agent;
    }

    public void removeAgent() {
        this.assignedAgent = null;
    }

    public void moveTo(SupportLevel newLevel, Department newDepartment) {
        this.level = newLevel;
        this.department = newDepartment;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    /** Puts the status and assigned agent back to earlier values (used when a comment is undone). */
    public void restore(TicketStatus previousStatus, User previousAgent) {
        this.status = previousStatus;
        this.assignedAgent = previousAgent;
    }

    public boolean isAssignedTo(User agent) {
        return assignedAgent != null && assignedAgent.sameAs(agent);
    }

    // ---- getters ----

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public SupportLevel getLevel() {
        return level;
    }

    public Department getDepartment() {
        return department;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public User getCustomer() {
        return customer;
    }

    public User getAssignedAgent() {
        return assignedAgent;
    }
}
