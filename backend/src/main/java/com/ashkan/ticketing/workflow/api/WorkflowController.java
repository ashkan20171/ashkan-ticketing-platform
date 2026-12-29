package com.ashkan.ticketing.workflow.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.user.domain.Team;
import com.ashkan.ticketing.user.repository.TeamRepository;
import com.ashkan.ticketing.workflow.domain.*;
import com.ashkan.ticketing.workflow.repository.*;
import com.ashkan.ticketing.workflow.service.WorkflowService;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.transaction.annotation.Transactional; import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController @RequestMapping("/api/v1/workflow")
public class WorkflowController {
 private final WorkflowRuleRepository rules; private final WorkflowExecutionRepository executions; private final TeamRepository teams; private final WorkflowService service;
 public WorkflowController(WorkflowRuleRepository r,WorkflowExecutionRepository e,TeamRepository t,WorkflowService s){rules=r;executions=e;teams=t;service=s;}
 @GetMapping("/rules") @PreAuthorize("hasRole('ADMIN')") @Transactional(readOnly=true) public ApiResponse<List<RuleDto>> rules(){return ApiResponse.success(rules.findAllByOrderByCategoryAsc().stream().map(this::dto).toList());}
 @PostMapping("/rules") @PreAuthorize("hasRole('ADMIN')") @Transactional public ResponseEntity<ApiResponse<RuleDto>> create(@Valid @RequestBody RuleRequest r){if(rules.findByCategoryAndEnabledTrue(r.category()).isPresent()||rules.findAll().stream().anyMatch(x->x.getCategory()==r.category()))throw new ResponseStatusException(HttpStatus.CONFLICT,"برای این دسته‌بندی قبلاً قانون تعریف شده است.");Team team=team(r.teamId());return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(dto(rules.save(new WorkflowRule(r.category(),team.getId(),r.priorityOverride(),r.enabled())))));}
 @PutMapping("/rules/{id}") @PreAuthorize("hasRole('ADMIN')") @Transactional public ApiResponse<RuleDto> update(@PathVariable String id,@Valid @RequestBody RuleRequest r){WorkflowRule rule=rules.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"قانون پیدا نشد."));Team team=team(r.teamId());if(rule.getCategory()!=r.category())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"دسته‌بندی قانون پس از ایجاد قابل تغییر نیست.");rule.update(team.getId(),r.priorityOverride(),r.enabled());return ApiResponse.success(dto(rule));}
 @DeleteMapping("/rules/{id}") @PreAuthorize("hasRole('ADMIN')") @Transactional public ApiResponse<Void> delete(@PathVariable String id){rules.delete(rules.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"قانون پیدا نشد.")));return ApiResponse.success(null);}
 @GetMapping("/executions") @PreAuthorize("hasRole('ADMIN')") @Transactional(readOnly=true)
 public ApiResponse<org.springframework.data.domain.Page<ExecutionDto>> executions(
   @RequestParam(defaultValue="0") @Min(0) int page,
   @RequestParam(defaultValue="25") @Min(1) @Max(100) int size) {
   var result=executions.findAllByOrderByCreatedAtDesc(org.springframework.data.domain.PageRequest.of(page,size));
   return ApiResponse.success(result.map(x->new ExecutionDto(x.getId(),x.getTicketId(),x.getRuleId(),x.getAction(),x.getDetail(),x.getAssignedUserId(),x.getCreatedAt())));
 }
 @GetMapping("/tickets/{ticketId}/history") @PreAuthorize("hasAnyRole('ADMIN','AGENT')") @Transactional(readOnly=true) public ApiResponse<List<ExecutionDto>> history(@PathVariable String ticketId){return ApiResponse.success(service.history(ticketId).stream().map(x->new ExecutionDto(x.getId(),x.getTicketId(),x.getRuleId(),x.getAction(),x.getDetail(),x.getAssignedUserId(),x.getCreatedAt())).toList());}
 private Team team(String id){return teams.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"تیم پشتیبانی پیدا نشد."));}
 private RuleDto dto(WorkflowRule r){Team t=teams.findById(r.getTeamId()).orElse(null);return new RuleDto(r.getId(),r.getCategory(),r.getTeamId(),t==null?"—":t.getName(),r.getPriorityOverride(),r.isEnabled(),r.getCreatedAt(),r.getUpdatedAt());}
 public record RuleRequest(@NotNull TicketCategory category,@NotBlank String teamId,TicketPriority priorityOverride,boolean enabled){}
 public record RuleDto(String id,TicketCategory category,String teamId,String teamName,TicketPriority priorityOverride,boolean enabled,java.time.Instant createdAt,java.time.Instant updatedAt){}
 public record ExecutionDto(String id,String ticketId,String ruleId,String action,String detail,String assignedUserId,java.time.Instant createdAt){}
}
