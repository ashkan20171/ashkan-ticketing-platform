package com.ashkan.ticketing.report.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_delivery_attempts", indexes = {
    @Index(name = "idx_report_delivery_attempted_at", columnList = "attempted_at"),
    @Index(name = "idx_report_delivery_status", columnList = "status")
})
public class ReportDeliveryAttempt {
    public enum Status { SUCCESS, FAILED }
    @Id @Column(length = 36, nullable = false, updatable = false)
    private String id = UUID.randomUUID().toString();
    @Column(nullable = false, length = 36) private String scheduleId;
    @Column(nullable = false, length = 190) private String recipientEmail;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12) private Status status;
    @Column(length = 36) private String archiveId;
    @Column(length = 500) private String errorMessage;
    @Column(nullable = false, updatable = false) private Instant attemptedAt = Instant.now();
    @Column(nullable = false) private long durationMs;
    protected ReportDeliveryAttempt() {}
    public ReportDeliveryAttempt(String scheduleId, String email, Status status, String archiveId, String error, long durationMs) {
        this.scheduleId=scheduleId; this.recipientEmail=email; this.status=status; this.archiveId=archiveId;
        this.errorMessage=error == null ? null : error.substring(0, Math.min(500, error.length())); this.durationMs=Math.max(0,durationMs);
    }
    public String getId(){return id;} public String getScheduleId(){return scheduleId;} public String getRecipientEmail(){return recipientEmail;}
    public Status getStatus(){return status;} public String getArchiveId(){return archiveId;} public String getErrorMessage(){return errorMessage;}
    public Instant getAttemptedAt(){return attemptedAt;} public long getDurationMs(){return durationMs;}
}
