package com.ashkan.ticketing.workflow.domain;

import com.ashkan.ticketing.ticket.domain.TicketCategory;
import com.ashkan.ticketing.ticket.domain.TicketPriority;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="workflow_rules", indexes=@Index(name="idx_workflow_rule_category_enabled", columnList="category,enabled"))
public class WorkflowRule {
    @Id @Column(length=36, nullable=false, updatable=false) private String id=UUID.randomUUID().toString();
    @Enumerated(EnumType.STRING) @Column(nullable=false, unique=true, length=32) private TicketCategory category;
    @Column(name="team_id", nullable=false, length=36) private String teamId;
    @Enumerated(EnumType.STRING) @Column(length=16) private TicketPriority priorityOverride;
    @Column(nullable=false) private boolean enabled=true;
    @Column(nullable=false, updatable=false) private Instant createdAt=Instant.now();
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    protected WorkflowRule(){}
    public WorkflowRule(TicketCategory category,String teamId,TicketPriority priorityOverride,boolean enabled){this.category=category;this.teamId=teamId;this.priorityOverride=priorityOverride;this.enabled=enabled;}
    public void update(String teamId,TicketPriority priorityOverride,boolean enabled){this.teamId=teamId;this.priorityOverride=priorityOverride;this.enabled=enabled;this.updatedAt=Instant.now();}
    public String getId(){return id;} public TicketCategory getCategory(){return category;} public String getTeamId(){return teamId;} public TicketPriority getPriorityOverride(){return priorityOverride;} public boolean isEnabled(){return enabled;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
