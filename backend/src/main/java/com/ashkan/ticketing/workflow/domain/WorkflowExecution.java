package com.ashkan.ticketing.workflow.domain;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="workflow_executions", indexes=@Index(name="idx_workflow_execution_ticket",columnList="ticket_id,created_at"))
public class WorkflowExecution {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @Column(name="ticket_id",nullable=false,length=36) private String ticketId;
 @Column(name="rule_id",length=36) private String ruleId;
 @Column(nullable=false,length=40) private String action;
 @Column(nullable=false,length=500) private String detail;
 @Column(name="assigned_user_id",length=36) private String assignedUserId;
 @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
 protected WorkflowExecution(){}
 public WorkflowExecution(String ticketId,String ruleId,String action,String detail,String assignedUserId){this.ticketId=ticketId;this.ruleId=ruleId;this.action=action;this.detail=detail;this.assignedUserId=assignedUserId;}
 public String getId(){return id;} public String getTicketId(){return ticketId;} public String getRuleId(){return ruleId;} public String getAction(){return action;} public String getDetail(){return detail;} public String getAssignedUserId(){return assignedUserId;} public Instant getCreatedAt(){return createdAt;}
}
