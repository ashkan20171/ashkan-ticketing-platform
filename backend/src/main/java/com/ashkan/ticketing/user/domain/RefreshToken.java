package com.ashkan.ticketing.user.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens", indexes = {
        @Index(name = "idx_refresh_token_hash", columnList = "tokenHash", unique = true),
        @Index(name = "idx_refresh_token_user", columnList = "user_id")
})
public class RefreshToken {
    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked = false;

    @Column(length=64) private String ipAddress;
    @Column(length=500) private String userAgent;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected RefreshToken() {}

    public RefreshToken(User user, String tokenHash, Instant expiresAt) {
        this(user, tokenHash, expiresAt, null, null);
    }
    public RefreshToken(User user, String tokenHash, Instant expiresAt, String ipAddress, String userAgent) {
        this.user = user; this.tokenHash = tokenHash; this.expiresAt = expiresAt;
        this.ipAddress = ipAddress; this.userAgent = userAgent;
    }

    public String getId(){return id;}
    public String getIpAddress(){return ipAddress;}
    public String getUserAgent(){return userAgent;}
    public Instant getCreatedAt(){return createdAt;}
    public User getUser() { return user; }
    public String getTokenHash() { return tokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public boolean isRevoked() { return revoked; }
    public boolean isExpired() { return !expiresAt.isAfter(Instant.now()); }
    public void revoke() { this.revoked = true; }
}
