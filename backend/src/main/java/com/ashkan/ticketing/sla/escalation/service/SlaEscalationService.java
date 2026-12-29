package com.ashkan.ticketing.sla.escalation.service;
import com.ashkan.ticketing.sla.escalation.domain.SlaEscalation;
import com.ashkan.ticketing.sla.escalation.repository.SlaEscalationRepository;
import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.UserRepository;
import com.ashkan.ticketing.notification.service.NotificationService;
import com.ashkan.ticketing.notification.domain.NotificationType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
public class SlaEscalationService {
 private final SlaEscalationRepository escalations; private final TicketRepository tickets; private final UserRepository users; private final NotificationService notifications;
 public SlaEscalationService(SlaEscalationRepository e,TicketRepository t,UserRepository u,NotificationService n){escalations=e;tickets=t;users=u;notifications=n;}
 @Transactional public void escalate(Ticket ticket,String reason){
   int level=reason.equals("RESOLUTION_BREACHED")?2:1;
   if(escalations.existsByTicketIdAndLevel(ticket.getId(),level)) return;
   escalations.save(new SlaEscalation(ticket.getId(),level,reason));
   List<User> admins=users.findAll().stream().filter(u->u.getRole()==Role.ADMIN && u.isEnabled()).toList();
   for(User admin:admins) notifications.notifyUser(admin,NotificationType.SLA_ALERT,"ارجاع سطح "+level+" تیکت",
      "تیکت «"+ticket.getTitle()+"» به دلیل "+(level==2?"نقض مهلت حل":"نقض مهلت پاسخ")+" نیازمند بررسی مدیریتی است.",ticket.getId());
 }
}
