package com.ashkan.ticketing.sla.domain;

import com.ashkan.ticketing.ticket.domain.TicketPriority;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="sla_policies", uniqueConstraints=@UniqueConstraint(name="uk_sla_priority", columnNames="priority"))
public class SlaPolicy {
    @Id @Column(length=36, nullable=false, updatable=false) private String id=UUID.randomUUID().toString();
    @Enumerated(EnumType.STRING) @Column(nullable=false, unique=true, length=16) private TicketPriority priority;
    @Column(nullable=false) private int firstResponseMinutes;
    @Column(nullable=false) private int resolutionMinutes;
    @Column(nullable=false) private int warningBeforeMinutes;
    @Column(nullable=false) private boolean enabled=true;
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    protected SlaPolicy() {}
    public SlaPolicy(TicketPriority priority,int firstResponseMinutes,int resolutionMinutes,int warningBeforeMinutes,boolean enabled){update(firstResponseMinutes,resolutionMinutes,warningBeforeMinutes,enabled);this.priority=priority;}
    public void update(int response,int resolution,int warning,boolean enabled){this.firstResponseMinutes=response;this.resolutionMinutes=resolution;this.warningBeforeMinutes=warning;this.enabled=enabled;this.updatedAt=Instant.now();}
    public String getId(){return id;} public TicketPriority getPriority(){return priority;} public int getFirstResponseMinutes(){return firstResponseMinutes;} public int getResolutionMinutes(){return resolutionMinutes;} public int getWarningBeforeMinutes(){return warningBeforeMinutes;} public boolean isEnabled(){return enabled;} public Instant getUpdatedAt(){return updatedAt;}
}
