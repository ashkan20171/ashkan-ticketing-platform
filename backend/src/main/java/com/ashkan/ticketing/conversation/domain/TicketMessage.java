package com.ashkan.ticketing.conversation.domain;

import com.ashkan.ticketing.ticket.domain.Ticket;
import com.ashkan.ticketing.user.domain.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticket_messages", indexes = @Index(name = "idx_ticket_messages_ticket_created", columnList = "ticket_id,created_at"))
public class TicketMessage {
    @Id @Column(length = 36, nullable = false, updatable = false)
    private String id = UUID.randomUUID().toString();
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "sender_id", nullable = false)
    private User sender;
    @Column(nullable = false, length = 10000)
    private String body;
    @Column(nullable = false, updatable = false) private Instant createdAt = Instant.now();
    protected TicketMessage() {}
    public TicketMessage(Ticket ticket, User sender, String body) { this.ticket = ticket; this.sender = sender; this.body = body; }
    public String getId() { return id; }
    public Ticket getTicket() { return ticket; }
    public User getSender() { return sender; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
