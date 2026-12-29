package com.ashkan.ticketing.sla.escalation.domain;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name="sla_escalations", uniqueConstraints=@UniqueConstraint(name="uk_sla_escalation_ticket_level", columnNames={"ticket_id","level"}))
public class SlaEscalation {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @Column(name="ticket_id",nullable=false,length=36) private String ticketId;
 @Column(nullable=false) private int level;
 @Column(nullable=false,length=32) private String reason;
 @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
 protected SlaEscalation(){}
 public SlaEscalation(String ticketId,int level,String reason){this.ticketId=ticketId;this.level=level;this.reason=reason;}
 public String getId(){return id;} public String getTicketId(){return ticketId;} public int getLevel(){return level;}
 public String getReason(){return reason;} public Instant getCreatedAt(){return createdAt;}
}
