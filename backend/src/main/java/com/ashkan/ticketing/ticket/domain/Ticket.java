package com.ashkan.ticketing.ticket.domain;

import com.ashkan.ticketing.user.domain.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tickets", indexes = {
        @Index(name = "idx_tickets_requester_created", columnList = "requester_id,created_at"),
        @Index(name = "idx_tickets_assignee_status", columnList = "assignee_id,status"),
        @Index(name = "idx_tickets_status_priority", columnList = "status,priority")
})
public class Ticket {
    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id = UUID.randomUUID().toString();

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 10000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TicketStatus status = TicketStatus.NEW;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketPriority priority = TicketPriority.MEDIUM;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    private Instant dueAt;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected Ticket() {}

    public Ticket(String title, String description, TicketCategory category, TicketPriority priority, User requester, Instant dueAt) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority == null ? TicketPriority.MEDIUM : priority;
        this.requester = requester;
        this.dueAt = dueAt;
    }

    @PreUpdate void touch() { updatedAt = Instant.now(); }
    public void updateContent(String title, String description, TicketCategory category) {
        if (title != null) this.title = title;
        if (description != null) this.description = description;
        if (category != null) this.category = category;
    }
    public void changePriority(TicketPriority priority) { if (priority != null) this.priority = priority; }
    public void changeStatus(TicketStatus status) { if (status != null) this.status = status; }
    public void assign(User assignee) { this.assignee = assignee; }
    public void changeDueAt(Instant dueAt) { this.dueAt = dueAt; }
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TicketCategory getCategory() { return category; }
    public TicketStatus getStatus() { return status; }
    public TicketPriority getPriority() { return priority; }
    public User getRequester() { return requester; }
    public User getAssignee() { return assignee; }
    public Instant getDueAt() { return dueAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
