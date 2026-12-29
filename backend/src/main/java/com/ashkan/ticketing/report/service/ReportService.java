package com.ashkan.ticketing.report.service;

import com.ashkan.ticketing.conversation.domain.TicketMessage;
import com.ashkan.ticketing.conversation.repository.TicketMessageRepository;
import com.ashkan.ticketing.report.api.ReportDtos.*;
import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {
    private final TicketRepository tickets;
    private final TicketMessageRepository messages;
    private final UserRepository users;
    public ReportService(TicketRepository tickets, TicketMessageRepository messages, UserRepository users) {
        this.tickets=tickets; this.messages=messages; this.users=users;
    }

    @Transactional(readOnly=true)
    public Dashboard dashboard(Instant from, Instant to, Authentication auth) {
        User actor = currentUser(auth); boolean staff = actor.getRole()!=Role.CUSTOMER;
        if (from==null || to==null || from.isAfter(to) || ChronoUnit.DAYS.between(from,to)>366)
            throw new IllegalArgumentException("بازه گزارش نامعتبر است؛ حداکثر بازه ۳۶۶ روز است.");
        List<Ticket> rows=tickets.findByCreatedAtBetween(from,to).stream()
                .filter(t -> staff || t.getRequester().getId().equals(actor.getId())).toList();
        Map<String,Long> statuses=count(rows, t->t.getStatus().name());
        Map<String,Long> priorities=count(rows, t->t.getPriority().name());
        Instant now=Instant.now();
        long overdue=rows.stream().filter(t->t.getDueAt()!=null && t.getDueAt().isBefore(now)
                && t.getStatus()!=TicketStatus.RESOLVED && t.getStatus()!=TicketStatus.CLOSED).count();
        List<Ticket> resolved=rows.stream().filter(t->t.getStatus()==TicketStatus.RESOLVED || t.getStatus()==TicketStatus.CLOSED).toList();
        double avgResolution=resolved.stream().mapToLong(t->Math.max(0,Duration.between(t.getCreatedAt(),t.getUpdatedAt()).toMinutes())).average().orElse(0)/60.0;
        Map<String,Ticket> byId=rows.stream().collect(Collectors.toMap(Ticket::getId,t->t));
        Map<String,Instant> firstStaffReply=new HashMap<>();
        if(staff) for(TicketMessage m:messages.findByCreatedAtBetween(from,to)) {
            Ticket t=byId.get(m.getTicket().getId());
            if(t!=null && m.getSender().getRole()!=Role.CUSTOMER)
                firstStaffReply.merge(t.getId(),m.getCreatedAt(),(a,b)->a.isBefore(b)?a:b);
        }
        double avgFirst=rows.stream().filter(t->firstStaffReply.containsKey(t.getId()))
                .mapToLong(t->Math.max(0,Duration.between(t.getCreatedAt(),firstStaffReply.get(t.getId())).toMinutes()))
                .average().orElse(0)/60.0;
        List<AgentPerformance> agents=staff ? agentStats(rows) : List.of();
        Map<LocalDate,Long> grouped=rows.stream().collect(Collectors.groupingBy(t->t.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(),TreeMap::new,Collectors.counting()));
        List<DailyCount> daily=grouped.entrySet().stream().map(e->new DailyCount(e.getKey().toString(),e.getValue())).toList();
        return new Dashboard(from,to,rows.size(),rows.stream().filter(t->t.getStatus()!=TicketStatus.RESOLVED && t.getStatus()!=TicketStatus.CLOSED).count(),overdue,avgResolution,avgFirst,statuses,priorities,agents,daily);
    }

    @Transactional(readOnly=true)
    public String exportCsv(Instant from, Instant to, Authentication auth) {
        User actor=currentUser(auth); boolean staff=actor.getRole()!=Role.CUSTOMER;
        if(from==null||to==null||from.isAfter(to)||ChronoUnit.DAYS.between(from,to)>366) throw new IllegalArgumentException("بازه گزارش نامعتبر است.");
        StringBuilder out=new StringBuilder("id,title,status,priority,category,requester,assignee,createdAt,dueAt\r
");
        for(Ticket t:tickets.findByCreatedAtBetween(from,to)) {
            if(!staff && !t.getRequester().getId().equals(actor.getId())) continue;
            out.append(csv(t.getId())).append(',').append(csv(t.getTitle())).append(',').append(t.getStatus()).append(',').append(t.getPriority()).append(',').append(t.getCategory()).append(',')
                .append(csv(t.getRequester().getEmail())).append(',').append(csv(t.getAssignee()==null?"":t.getAssignee().getEmail())).append(',')
                .append(t.getCreatedAt()).append(',').append(t.getDueAt()==null?"":t.getDueAt()).append("\r
");
        }
        return "\uFEFF"+out;
    }
    private List<AgentPerformance> agentStats(List<Ticket> rows) {
        Map<String,List<Ticket>> assigned=rows.stream().filter(t->t.getAssignee()!=null).collect(Collectors.groupingBy(t->t.getAssignee().getId()));
        return assigned.entrySet().stream().map(e->{User u=e.getValue().get(0).getAssignee(); long done=e.getValue().stream().filter(t->t.getStatus()==TicketStatus.RESOLVED||t.getStatus()==TicketStatus.CLOSED).count(); return new AgentPerformance(u.getId(),u.getFullName(),e.getValue().size(),done);}).sorted(Comparator.comparingLong(AgentPerformance::assigned).reversed()).toList();
    }
    private Map<String,Long> count(List<Ticket> rows, java.util.function.Function<Ticket,String> key){return rows.stream().collect(Collectors.groupingBy(key,TreeMap::new,Collectors.counting()));}
    private String csv(String value){String v=value==null?"":value;return "\""+v.replace("\"","\"\"")+"\"";}
    private User currentUser(Authentication auth){return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}
}
