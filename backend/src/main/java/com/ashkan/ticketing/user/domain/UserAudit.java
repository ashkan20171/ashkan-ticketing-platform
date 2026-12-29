package com.ashkan.ticketing.user.domain;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="user_audit_logs", indexes=@Index(name="idx_user_audit_target_time",columnList="targetUserId,createdAt"))
public class UserAudit {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @Column(name="target_user_id",nullable=false,length=36) private String targetUserId; @Column(nullable=false,length=190) private String actorEmail;
 @Column(nullable=false,length=40) private String action; @Column(length=500) private String details;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now(); protected UserAudit(){}
 public UserAudit(String targetUserId,String actorEmail,String action,String details){this.targetUserId=targetUserId;this.actorEmail=actorEmail;this.action=action;this.details=details;}
 public String getId(){return id;} public String getTargetUserId(){return targetUserId;} public String getActorEmail(){return actorEmail;} public String getAction(){return action;} public String getDetails(){return details;} public Instant getCreatedAt(){return createdAt;}
}
