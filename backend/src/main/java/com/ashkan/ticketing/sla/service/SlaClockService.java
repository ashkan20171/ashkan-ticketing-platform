package com.ashkan.ticketing.sla.service;
import com.ashkan.ticketing.sla.calendar.BusinessTimeCalculator;
import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.repository.TicketStatusTransitionRepository;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;
@Service
public class SlaClockService {
 private final BusinessTimeCalculator businessTime;
 private final TicketStatusTransitionRepository history;
 public SlaClockService(BusinessTimeCalculator b,TicketStatusTransitionRepository h){businessTime=b;history=h;}

 public ClockView calculate(Ticket ticket,long targetBusinessMinutes,Instant now){
   List<TicketStatusTransition> transitions=history.findByTicketIdOrderByChangedAtAsc(ticket.getId());
   long paused=0; Instant pauseStart=null;
   for(TicketStatusTransition tr:transitions){
     if(tr.getToStatus()==TicketStatus.WAITING_FOR_CUSTOMER && pauseStart==null) pauseStart=tr.getChangedAt();
     else if(tr.getFromStatus()==TicketStatus.WAITING_FOR_CUSTOMER && pauseStart!=null){
       paused += Math.max(0,businessTime.businessMinutesBetween(pauseStart,tr.getChangedAt())); pauseStart=null;
     }
   }
   boolean currentlyPaused=ticket.getStatus()==TicketStatus.WAITING_FOR_CUSTOMER && pauseStart!=null;
   Instant effectiveNow=currentlyPaused?pauseStart:now;
   long elapsed=Math.max(0,businessTime.businessMinutesBetween(ticket.getCreatedAt(),effectiveNow)-paused);
   long remaining=Math.max(0,targetBusinessMinutes-elapsed);
   Instant due=businessTime.addBusinessMinutes(effectiveNow,remaining);
   return new ClockView(targetBusinessMinutes,elapsed,remaining,due,currentlyPaused,remaining==0);
 }
 public record ClockView(long targetBusinessMinutes,long elapsedBusinessMinutes,long remainingBusinessMinutes,
                         Instant dueAt,boolean paused,boolean breached){}
}
