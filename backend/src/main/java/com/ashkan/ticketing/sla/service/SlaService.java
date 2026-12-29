package com.ashkan.ticketing.sla.service;

import com.ashkan.ticketing.conversation.repository.TicketMessageRepository;
import com.ashkan.ticketing.notification.domain.NotificationType;
import com.ashkan.ticketing.notification.service.NotificationService;
import com.ashkan.ticketing.sla.domain.*;
import com.ashkan.ticketing.sla.repository.*;
import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.User;
import org.springframework.http.HttpStatus; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import org.springframework.web.server.ResponseStatusException;
import java.time.*; import java.util.*;

@Service
public class SlaService {
 private final SlaPolicyRepository policies; private final SlaEventRepository events; private final TicketRepository tickets; private final TicketMessageRepository messages; private final NotificationService notifications; private final com.ashkan.ticketing.sla.calendar.BusinessTimeCalculator businessTime; private final com.ashkan.ticketing.sla.escalation.service.SlaEscalationService escalationService;
 private final SlaClockService clock; private final SlaMonitorSettingsRepository monitorSettings;
 public SlaService(SlaPolicyRepository p,SlaEventRepository e,TicketRepository t,TicketMessageRepository m,NotificationService n,com.ashkan.ticketing.sla.calendar.BusinessTimeCalculator businessTime,com.ashkan.ticketing.sla.escalation.service.SlaEscalationService escalationService,SlaClockService clock,SlaMonitorSettingsRepository monitorSettings){policies=p;events=e;tickets=t;messages=m;notifications=n;this.businessTime=businessTime;this.escalationService=escalationService;this.clock=clock;this.monitorSettings=monitorSettings;}
 @Transactional public List<SlaPolicy> policies(){if(policies.count()==0){policies.save(new SlaPolicy(TicketPriority.URGENT,15,240,5,true));policies.save(new SlaPolicy(TicketPriority.HIGH,60,480,15,true));policies.save(new SlaPolicy(TicketPriority.MEDIUM,240,1440,60,true));policies.save(new SlaPolicy(TicketPriority.LOW,480,2880,120,true));}return policies.findAllByOrderByPriorityAsc();}
 @Transactional public SlaPolicy update(String id,int response,int resolution,int warning,boolean enabled){if(response<1||resolution<1||warning<0)throw new IllegalArgumentException("زمان‌های SLA باید معتبر و مثبت باشند.");SlaPolicy p=policies.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"سیاست SLA پیدا نشد."));p.update(response,resolution,warning,enabled);return p;}
 @Transactional(readOnly=true) public List<SlaStatus> status(){Instant now=Instant.now();Map<TicketPriority,SlaPolicy> map=new EnumMap<>(TicketPriority.class);policies.findAll().forEach(p->map.put(p.getPriority(),p));List<SlaStatus> out=new ArrayList<>();for(Ticket t:tickets.findAll()){if(t.getStatus()==TicketStatus.RESOLVED||t.getStatus()==TicketStatus.CLOSED)continue;SlaPolicy p=map.get(t.getPriority());if(p==null||!p.isEnabled())continue;boolean responded=messages.findByTicket_IdOrderByCreatedAtAsc(t.getId()).stream().anyMatch(m->m.getSender().getRole()!=com.ashkan.ticketing.user.domain.Role.CUSTOMER);SlaClockService.ClockView responseClock=clock.calculate(t,p.getFirstResponseMinutes(),now);
 SlaClockService.ClockView resolutionClock=clock.calculate(t,p.getResolutionMinutes(),now);
 Instant responseDue=responseClock.dueAt();Instant resolutionDue=resolutionClock.dueAt();String responseState=responded?"MET":(responseClock.paused()?"PAUSED":(responseClock.breached()?"BREACHED":state(now,responseDue)));String resolutionState=resolutionClock.breached()?"BREACHED":(resolutionClock.paused()?"PAUSED":state(now,resolutionDue));out.add(new SlaStatus(t.getId(),t.getTitle(),t.getPriority().name(),t.getStatus().name(),responseDue,resolutionDue,responseState,resolutionState));}return out;}
 private String state(Instant now,Instant due){return now.isAfter(due)?"BREACHED":"ON_TRACK";}
 @Transactional(readOnly=true) public MonitorSettingsView monitorSettings(){SlaMonitorSettings setting=monitorSettings.findById("global").orElse(null);return new MonitorSettingsView(setting==null||setting.isEnabled(),setting==null?null:setting.getUpdatedAt());}
 @Transactional public MonitorSettingsView updateMonitorSettings(boolean enabled){SlaMonitorSettings setting=monitorSettings.findById("global").orElseGet(SlaMonitorSettings::new);setting.setEnabled(enabled);monitorSettings.save(setting);return new MonitorSettingsView(setting.isEnabled(),setting.getUpdatedAt());}
 @Scheduled(fixedDelayString="${app.sla.scan-interval-ms:60000}") @Transactional public void scan(){
   SlaMonitorSettings setting=monitorSettings.findById("global").orElseGet(()->monitorSettings.save(new SlaMonitorSettings()));
   if(!setting.isEnabled()) return;
   if(policies.count()==0) policies();
   Instant now=Instant.now(); Map<TicketPriority,SlaPolicy> map=new EnumMap<>(TicketPriority.class);
   policies.findAll().forEach(policy->map.put(policy.getPriority(),policy));
   for(Ticket ticket:tickets.findAll()){
     if(ticket.getStatus()==TicketStatus.RESOLVED||ticket.getStatus()==TicketStatus.CLOSED) continue;
     SlaPolicy policy=map.get(ticket.getPriority()); if(policy==null||!policy.isEnabled()) continue;
     boolean responded=messages.findByTicket_IdOrderByCreatedAtAsc(ticket.getId()).stream()
       .anyMatch(message->message.getSender().getRole()!=com.ashkan.ticketing.user.domain.Role.CUSTOMER);
     SlaClockService.ClockView responseClock=clock.calculate(ticket,policy.getFirstResponseMinutes(),now);
     SlaClockService.ClockView resolutionClock=clock.calculate(ticket,policy.getResolutionMinutes(),now);
     if(!responded&&!responseClock.paused()) check(ticket,"FIRST_RESPONSE",responseClock.dueAt(),policy.getWarningBeforeMinutes(),now);
     if(!resolutionClock.paused()) check(ticket,"RESOLUTION",resolutionClock.dueAt(),policy.getWarningBeforeMinutes(),now);
   }
 }
 public record MonitorSettingsView(boolean enabled,Instant updatedAt){}
 private void check(Ticket t,String metric,Instant due,int warningMinutes,Instant now){String state=now.isAfter(due)?"BREACHED":"WARNING";Instant warningAt=due.minusSeconds(warningMinutes*60L);if(now.isBefore(warningAt))return;String key=metric+"_"+state;if(events.existsByTicketIdAndEventKey(t.getId(),key))return;events.save(new SlaEvent(t.getId(),key,state));Set<User> recipients=new LinkedHashSet<>();recipients.add(t.getRequester());if(t.getAssignee()!=null)recipients.add(t.getAssignee());for(User u:recipients)notifications.notifyUser(u,NotificationType.SLA_ALERT,state.equals("BREACHED")?"مهلت SLA نقض شد":"هشدار نزدیک‌شدن به مهلت SLA", "مهلت "+(metric.equals("FIRST_RESPONSE")?"اولین پاسخ":"حل تیکت")+" برای تیکت «"+t.getTitle()+"» "+(state.equals("BREACHED")?"گذشته است.":"در آستانه پایان است."),t.getId()); if(state.equals("BREACHED")) escalationService.escalate(t,metric.equals("RESOLUTION")?"RESOLUTION_BREACHED":"FIRST_RESPONSE_BREACHED");}
 public record SlaStatus(String ticketId,String title,String priority,String status,Instant firstResponseDueAt,Instant resolutionDueAt,String firstResponseState,String resolutionState){}
}
