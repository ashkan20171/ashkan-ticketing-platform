package com.ashkan.ticketing.conversation.domain;

import com.ashkan.ticketing.ticket.domain.Ticket;
import com.ashkan.ticketing.user.domain.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticket_activities", indexes = @Index(name = "idx_ticket_activities_ticket_created", columnList = "ticket_id,created_at"))
public class TicketActivity {
    @Id @Column(length = 36, nullable = false, updatable = false) private String id = UUID.randomUUID().toString();
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "ticket_id", nullable = false) private Ticket ticket;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "actor_id", nullable = false) private User actor;
    @Column(nullable = false, length = 60) private String eventType;
    @Column(length = 500) private String details;
    @Column(nullable = false, updatable = false) private Instant createdAt = Instant.now();
    protected TicketActivity() {}
    public TicketActivity(Ticket ticket, User actor, String eventType, String details) { this.ticket=ticket; this.actor=actor; this.eventType=eventType; this.details=details; }
    public String getId(){return id;} public Ticket getTicket(){return ticket;} public User getActor(){return actor;}
    public String getEventType(){return eventType;} public String getDetails(){return details;} public Instant getCreatedAt(){return createdAt;}
}
