package com.ashkan.ticketing.ticket.domain;
import com.ashkan.ticketing.user.domain.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="ticket_status_transitions", indexes=@Index(name="idx_ticket_status_history", columnList="ticket_id,changed_at"))
public class TicketStatusTransition {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @Column(name="ticket_id",nullable=false,length=36) private String ticketId;
 @Enumerated(EnumType.STRING) @Column(name="from_status",length=32) private TicketStatus fromStatus;
 @Enumerated(EnumType.STRING) @Column(name="to_status",nullable=false,length=32) private TicketStatus toStatus;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="actor_id",nullable=false) private User actor;
 @Column(nullable=false,updatable=false) private Instant changedAt=Instant.now();
 protected TicketStatusTransition(){}
 public TicketStatusTransition(String ticketId,TicketStatus fromStatus,TicketStatus toStatus,User actor){this.ticketId=ticketId;this.fromStatus=fromStatus;this.toStatus=toStatus;this.actor=actor;}
 public String getId(){return id;} public String getTicketId(){return ticketId;} public TicketStatus getFromStatus(){return fromStatus;}
 public TicketStatus getToStatus(){return toStatus;} public User getActor(){return actor;} public Instant getChangedAt(){return changedAt;}
}
