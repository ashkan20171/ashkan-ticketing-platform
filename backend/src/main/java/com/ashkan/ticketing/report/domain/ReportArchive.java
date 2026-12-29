package com.ashkan.ticketing.report.domain;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="report_archives")
public class ReportArchive {
 @Id @Column(length=36) private String id=UUID.randomUUID().toString();
 @Column(nullable=false,length=190) private String recipientEmail;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private ReportFrequency frequency;
 @Column(nullable=false) private Instant periodFrom; @Column(nullable=false) private Instant periodTo;
 @Column(nullable=false) private Instant generatedAt=Instant.now();
 @Column(nullable=false,columnDefinition="TEXT") private String csvContent;
 protected ReportArchive(){}
 public ReportArchive(String email,ReportFrequency f,Instant from,Instant to,String csv){recipientEmail=email;frequency=f;periodFrom=from;periodTo=to;csvContent=csv;}
 public String getId(){return id;} public String getRecipientEmail(){return recipientEmail;} public ReportFrequency getFrequency(){return frequency;} public Instant getPeriodFrom(){return periodFrom;} public Instant getPeriodTo(){return periodTo;} public Instant getGeneratedAt(){return generatedAt;} public String getCsvContent(){return csvContent;}
}
