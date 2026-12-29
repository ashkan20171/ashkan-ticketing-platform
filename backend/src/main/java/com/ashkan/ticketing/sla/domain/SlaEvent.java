package com.ashkan.ticketing.sla.domain;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="sla_events", uniqueConstraints=@UniqueConstraint(name="uk_sla_event_key",columnNames={"ticket_id","event_key"}))
public class SlaEvent {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @Column(name="ticket_id",nullable=false,length=36) private String ticketId;
 @Column(name="event_key",nullable=false,length=64) private String eventKey;
 @Column(nullable=false,length=24) private String eventType;
 @Column(nullable=false) private Instant occurredAt=Instant.now();
 protected SlaEvent(){} public SlaEvent(String ticketId,String eventKey,String eventType){this.ticketId=ticketId;this.eventKey=eventKey;this.eventType=eventType;}
 public String getId(){return id;} public String getTicketId(){return ticketId;} public String getEventKey(){return eventKey;} public String getEventType(){return eventType;} public Instant getOccurredAt(){return occurredAt;}
}
