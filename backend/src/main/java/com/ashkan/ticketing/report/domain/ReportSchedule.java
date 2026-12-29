package com.ashkan.ticketing.report.domain;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="report_schedules")
public class ReportSchedule {
 @Id @Column(length=36) private String id=UUID.randomUUID().toString();
 @Column(nullable=false,length=190) private String recipientEmail;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private ReportFrequency frequency;
 @Column(nullable=false) private int lookbackDays;
 @Column(nullable=false) private boolean enabled=true;
 @Column(nullable=false,length=190) private String createdBy;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 private Instant lastRunAt;
 protected ReportSchedule(){}
 public ReportSchedule(String email,ReportFrequency frequency,int days,String createdBy){this.recipientEmail=email;this.frequency=frequency;this.lookbackDays=days;this.createdBy=createdBy;}
 public String getId(){return id;} public String getRecipientEmail(){return recipientEmail;} public ReportFrequency getFrequency(){return frequency;} public int getLookbackDays(){return lookbackDays;} public boolean isEnabled(){return enabled;} public String getCreatedBy(){return createdBy;} public Instant getCreatedAt(){return createdAt;} public Instant getLastRunAt(){return lastRunAt;} public void setEnabled(boolean v){enabled=v;} public void markRun(Instant at){lastRunAt=at;}
}
