package com.ashkan.ticketing.workflow.service;

import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.*;
import com.ashkan.ticketing.workflow.domain.*;
import com.ashkan.ticketing.workflow.repository.*;
import org.springframework.http.HttpStatus; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class WorkflowService {
 private final WorkflowRuleRepository rules; private final WorkflowExecutionRepository executions; private final TeamRepository teams; private final UserRepository users; private final TicketRepository tickets;
 public WorkflowService(WorkflowRuleRepository r,WorkflowExecutionRepository e,TeamRepository teams,UserRepository users,TicketRepository tickets){this.rules=r;this.executions=e;this.teams=teams;this.users=users;this.tickets=tickets;}
 @Transactional public void applyOnCreate(Ticket ticket){Optional<WorkflowRule> match=rules.findByCategoryAndEnabledTrue(ticket.getCategory());if(match.isEmpty())return;WorkflowRule rule=match.get();if(rule.getPriorityOverride()!=null)ticket.changePriority(rule.getPriorityOverride());Team team=teams.findById(rule.getTeamId()).orElse(null);if(team==null){executions.save(new WorkflowExecution(ticket.getId(),rule.getId(),"RULE_SKIPPED","تیم تعریف‌شده برای قانون پیدا نشد.",null));return;}List<User> candidates=team.getMembers().stream().filter(User::isEnabled).filter(u->u.getRole()==Role.AGENT||u.getRole()==Role.ADMIN).toList();User chosen=candidates.stream().min(Comparator.comparingLong(u->tickets.countByAssignee_IdAndStatusNotIn(u.getId(),List.of(TicketStatus.RESOLVED,TicketStatus.CLOSED)))).orElse(null);if(chosen==null){executions.save(new WorkflowExecution(ticket.getId(),rule.getId(),"NO_AVAILABLE_AGENT","در تیم انتخاب‌شده کارشناس فعالی وجود ندارد.",null));return;}ticket.assign(chosen);if(ticket.getStatus()==TicketStatus.NEW)ticket.changeStatus(TicketStatus.OPEN);executions.save(new WorkflowExecution(ticket.getId(),rule.getId(),"AUTO_ASSIGNED","ارجاع خودکار براساس دسته‌بندی "+ticket.getCategory().name(),chosen.getId()));}
 public void validateTransition(TicketStatus from,TicketStatus to,Role actor){if(to==null||from==to)return;boolean allowed=switch(from){case NEW -> to==TicketStatus.OPEN||to==TicketStatus.CLOSED;case OPEN -> to==TicketStatus.IN_PROGRESS||to==TicketStatus.WAITING_FOR_CUSTOMER||to==TicketStatus.RESOLVED||to==TicketStatus.CLOSED;case IN_PROGRESS -> to==TicketStatus.WAITING_FOR_CUSTOMER||to==TicketStatus.RESOLVED||to==TicketStatus.OPEN;case WAITING_FOR_CUSTOMER -> to==TicketStatus.IN_PROGRESS||to==TicketStatus.RESOLVED||to==TicketStatus.CLOSED;case RESOLVED -> to==TicketStatus.CLOSED||to==TicketStatus.OPEN;case CLOSED -> to==TicketStatus.OPEN;};if(!allowed)throw new ResponseStatusException(HttpStatus.CONFLICT,"تغییر وضعیت انتخاب‌شده در گردش کار مجاز نیست.");if(actor==Role.CUSTOMER&&to!=TicketStatus.CLOSED)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"مشتری اجازه تغییر این وضعیت را ندارد.");}
 @Transactional(readOnly=true) public List<WorkflowExecution> history(String ticketId){return executions.findTop100ByTicketIdOrderByCreatedAtDesc(ticketId);}
}
