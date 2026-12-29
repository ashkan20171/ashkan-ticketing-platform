package com.ashkan.ticketing.notification.domain;

import com.ashkan.ticketing.user.domain.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="notifications", indexes={@Index(name="idx_notifications_user_created",columnList="recipient_id,created_at"),@Index(name="idx_notifications_user_read",columnList="recipient_id,read_at")})
public class Notification {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="recipient_id",nullable=false) private User recipient;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private NotificationType type;
 @Column(nullable=false,length=160) private String title;
 @Column(nullable=false,length=500) private String body;
 @Column(length=36) private String ticketId;
 @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
 private Instant readAt;
 protected Notification(){}
 public Notification(User recipient,NotificationType type,String title,String body,String ticketId){this.recipient=recipient;this.type=type;this.title=title;this.body=body;this.ticketId=ticketId;}
 public void markRead(){if(readAt==null)readAt=Instant.now();}
 public String getId(){return id;} public User getRecipient(){return recipient;} public NotificationType getType(){return type;} public String getTitle(){return title;} public String getBody(){return body;} public String getTicketId(){return ticketId;} public Instant getCreatedAt(){return createdAt;} public Instant getReadAt(){return readAt;} public boolean isRead(){return readAt!=null;}
}
