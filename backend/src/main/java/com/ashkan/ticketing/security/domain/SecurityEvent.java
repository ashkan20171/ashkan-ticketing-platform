package com.ashkan.ticketing.security.domain;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="security_events",indexes={
 @Index(name="idx_security_events_created",columnList="created_at"),
 @Index(name="idx_security_events_email",columnList="email")
})
public class SecurityEvent {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @Column(nullable=false,length=48) private String eventType;
 @Column(length=190) private String email;
 @Column(length=64) private String ipAddress;
 @Column(length=500) private String userAgent;
 @Column(length=500) private String details;
 @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
 protected SecurityEvent(){}
 public SecurityEvent(String type,String email,String ip,String agent,String details){
  this.eventType=type;this.email=email;this.ipAddress=ip;this.userAgent=agent;this.details=details;
 }
 public String getId(){return id;} public String getEventType(){return eventType;} public String getEmail(){return email;}
 public String getIpAddress(){return ipAddress;} public String getUserAgent(){return userAgent;}
 public String getDetails(){return details;} public Instant getCreatedAt(){return createdAt;}
}
