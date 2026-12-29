package com.ashkan.ticketing.notification.service;

import com.ashkan.ticketing.notification.domain.*;
import com.ashkan.ticketing.notification.repository.NotificationRepository;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class NotificationService {
 private final NotificationRepository notifications; private final UserRepository users; private final SimpMessagingTemplate messaging;
 public NotificationService(NotificationRepository notifications,UserRepository users,SimpMessagingTemplate messaging){this.notifications=notifications;this.users=users;this.messaging=messaging;}
 @Transactional public void notifyUser(User recipient,NotificationType type,String title,String body,String ticketId){ Notification saved=notifications.save(new Notification(recipient,type,title,body,ticketId)); messaging.convertAndSendToUser(recipient.getEmail(),"/queue/notifications",com.ashkan.ticketing.notification.api.NotificationDtos.NotificationView.from(saved)); }
 @Transactional public void notifyTicketMessage(User sender,com.ashkan.ticketing.ticket.domain.Ticket ticket){
  Set<User> recipients=new LinkedHashSet<>();
  if(!ticket.getRequester().getId().equals(sender.getId())) recipients.add(ticket.getRequester());
  if(ticket.getAssignee()!=null && !ticket.getAssignee().getId().equals(sender.getId())) recipients.add(ticket.getAssignee());
  if(ticket.getAssignee()==null && sender.getRole()==Role.CUSTOMER) users.findAll().stream().filter(u->u.getRole()==Role.AGENT||u.getRole()==Role.ADMIN).limit(50).forEach(recipients::add);
  for(User recipient:recipients) notifyUser(recipient,NotificationType.NEW_MESSAGE,"پاسخ جدید در تیکت", "در تیکت «"+ticket.getTitle()+"» پیام جدیدی ثبت شده است.",ticket.getId());
 }
 @Transactional(readOnly=true) public Page<com.ashkan.ticketing.notification.api.NotificationDtos.NotificationView> list(String email,int page,int size){User user=user(email);Pageable pageable=PageRequest.of(Math.max(0,page),Math.min(50,Math.max(1,size)));return notifications.findByRecipient_IdOrderByCreatedAtDesc(user.getId(),pageable).map(com.ashkan.ticketing.notification.api.NotificationDtos.NotificationView::from);}
 @Transactional(readOnly=true) public long unreadCount(String email){return notifications.countByRecipient_IdAndReadAtIsNull(user(email).getId());}
 @Transactional public com.ashkan.ticketing.notification.api.NotificationDtos.NotificationView markRead(String email,String id){User user=user(email);Notification n=notifications.findByIdAndRecipient_Id(id,user.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"اعلان پیدا نشد."));n.markRead();return com.ashkan.ticketing.notification.api.NotificationDtos.NotificationView.from(n);}
 @Transactional public int markAllRead(String email){User user=user(email);return notifications.markAllRead(user.getId(),java.time.Instant.now());}
 private User user(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"کاربر پیدا نشد."));}
}
