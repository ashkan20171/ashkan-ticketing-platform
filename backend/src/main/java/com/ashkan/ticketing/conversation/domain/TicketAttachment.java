package com.ashkan.ticketing.conversation.domain;

import com.ashkan.ticketing.ticket.domain.Ticket;
import com.ashkan.ticketing.user.domain.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticket_attachments", indexes = @Index(name = "idx_ticket_attachments_ticket", columnList = "ticket_id"))
public class TicketAttachment {
    @Id @Column(length = 36, nullable = false, updatable = false) private String id = UUID.randomUUID().toString();
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "ticket_id", nullable = false) private Ticket ticket;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "uploaded_by_id", nullable = false) private User uploadedBy;
    @Column(nullable = false, length = 255) private String originalName;
    @Column(nullable = false, length = 100) private String contentType;
    @Column(nullable = false) private long size;
    @Column(nullable = false, unique = true, length = 100) private String storageKey;
    @Column(nullable = false, updatable = false) private Instant createdAt = Instant.now();
    protected TicketAttachment() {}
    public TicketAttachment(Ticket ticket, User uploadedBy, String originalName, String contentType, long size, String storageKey) {
        this.ticket = ticket; this.uploadedBy = uploadedBy; this.originalName = originalName; this.contentType = contentType; this.size = size; this.storageKey = storageKey;
    }
    public String getId() { return id; } public Ticket getTicket() { return ticket; } public User getUploadedBy() { return uploadedBy; }
    public String getOriginalName() { return originalName; } public String getContentType() { return contentType; }
    public long getSize() { return size; } public String getStorageKey() { return storageKey; } public Instant getCreatedAt() { return createdAt; }
}
