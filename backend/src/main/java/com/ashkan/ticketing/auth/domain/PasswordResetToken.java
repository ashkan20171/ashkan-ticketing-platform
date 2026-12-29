package com.ashkan.ticketing.auth.domain;
import com.ashkan.ticketing.user.domain.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="password_reset_tokens",indexes={
 @Index(name="idx_password_reset_hash",columnList="tokenHash",unique=true),
 @Index(name="idx_password_reset_user",columnList="user_id")})
public class PasswordResetToken {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @Column(nullable=false,length=64,unique=true) private String tokenHash;
 @Column(nullable=false) private Instant expiresAt;
 @Column(nullable=false) private boolean used=false;
 @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
 protected PasswordResetToken(){}
 public PasswordResetToken(User user,String tokenHash,Instant expiresAt){this.user=user;this.tokenHash=tokenHash;this.expiresAt=expiresAt;}
 public User getUser(){return user;} public boolean isValid(){return !used&&expiresAt.isAfter(Instant.now());} public void markUsed(){used=true;}
}
