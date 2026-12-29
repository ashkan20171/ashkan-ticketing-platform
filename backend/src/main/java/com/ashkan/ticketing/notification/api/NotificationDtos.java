package com.ashkan.ticketing.notification.api;
import com.ashkan.ticketing.notification.domain.Notification;
import java.time.Instant;
public final class NotificationDtos { private NotificationDtos(){} public record NotificationView(String id,String type,String title,String body,String ticketId,Instant createdAt,Instant readAt,boolean read){ public static NotificationView from(Notification n){return new NotificationView(n.getId(),n.getType().name(),n.getTitle(),n.getBody(),n.getTicketId(),n.getCreatedAt(),n.getReadAt(),n.isRead());}} public record UnreadCount(long count){} }
