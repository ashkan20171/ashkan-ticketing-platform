package com.ashkan.ticketing.notification.domain;

import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.domain.User;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotificationReadTrackingTest {
 @Test void notificationStartsUnreadAndCanBeMarkedRead(){
  User user=new User("Test Customer","test@example.com","hash",Role.CUSTOMER);
  Notification notification=new Notification(user,NotificationType.NEW_MESSAGE,"New message","A reply arrived","ticket-1");
  assertFalse(notification.isRead());
  assertNull(notification.getReadAt());
  notification.markRead();
  assertTrue(notification.isRead());
  assertNotNull(notification.getReadAt());
  var firstRead=notification.getReadAt();
  notification.markRead();
  assertEquals(firstRead,notification.getReadAt());
 }
}
