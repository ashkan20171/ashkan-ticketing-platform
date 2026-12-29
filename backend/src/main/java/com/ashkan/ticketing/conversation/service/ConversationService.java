package com.ashkan.ticketing.conversation.service;

import com.ashkan.ticketing.conversation.domain.*;
import com.ashkan.ticketing.conversation.repository.*;
import com.ashkan.ticketing.ticket.domain.Ticket;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.UserRepository;
import com.ashkan.ticketing.notification.service.NotificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.springframework.security.core.Authentication;

@Service
public class ConversationService {
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf", "text/plain",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private final TicketRepository tickets; private final UserRepository users; private final NotificationService notificationService;
    private final TicketMessageRepository messages; private final TicketAttachmentRepository attachments; private final TicketActivityRepository activities;
    private final Path uploadRoot; private final long maxFileBytes;

    public ConversationService(TicketRepository tickets, UserRepository users, TicketMessageRepository messages,
            TicketAttachmentRepository attachments, TicketActivityRepository activities, NotificationService notificationService,
            @Value("${app.storage.upload-dir:./data/uploads}") String uploadDir,
            @Value("${app.storage.max-file-size-bytes:10485760}") long maxFileBytes) {
        this.tickets=tickets; this.users=users; this.messages=messages; this.attachments=attachments; this.activities=activities; this.notificationService=notificationService;
        this.uploadRoot=Paths.get(uploadDir).toAbsolutePath().normalize(); this.maxFileBytes=maxFileBytes;
    }

    @Transactional(readOnly = true)
    public List<MessageView> listMessages(String ticketId, Authentication auth) {
        Ticket ticket=accessibleTicket(ticketId, auth);
        return messages.findByTicket_IdOrderByCreatedAtAsc(ticket.getId()).stream().map(this::messageView).toList();
    }

    @Transactional
    public MessageView addMessage(String ticketId, String body, Authentication auth) {
        User actor=currentUser(auth); Ticket ticket=accessibleTicket(ticketId, auth);
        if(body==null || body.isBlank() || body.trim().length()>10000) throw new IllegalArgumentException("متن پیام باید بین ۱ تا ۱۰۰۰۰ نویسه باشد.");
        TicketMessage saved=messages.save(new TicketMessage(ticket,actor,body.trim()));
        activities.save(new TicketActivity(ticket,actor,"MESSAGE_ADDED","پیام جدید ثبت شد."));
        notificationService.notifyTicketMessage(actor,ticket);
        return messageView(saved);
    }

    @Transactional
    public AttachmentView upload(String ticketId, MultipartFile file, Authentication auth) {
        User actor=currentUser(auth); Ticket ticket=accessibleTicket(ticketId, auth);
        if(file==null || file.isEmpty()) throw new IllegalArgumentException("فایل خالی است.");
        if(file.getSize()>maxFileBytes) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"حجم فایل از حد مجاز بیشتر است.");
        String contentType=Optional.ofNullable(file.getContentType()).orElse("application/octet-stream").toLowerCase(Locale.ROOT);
        if(!ALLOWED_TYPES.contains(contentType)) throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"نوع فایل مجاز نیست.");
        String original=Optional.ofNullable(file.getOriginalFilename()).orElse("attachment").replace('\\','/');
        original=original.substring(original.lastIndexOf('/')+1).replaceAll("[^\\p{L}\\p{N}._ -]","_");
        if(original.isBlank()) original="attachment";
        String extension=original.contains(".") ? original.substring(original.lastIndexOf(".")+1).toLowerCase(Locale.ROOT) : "";
        if(!Set.of("jpg","jpeg","png","webp","pdf","txt","docx","xlsx").contains(extension))
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"پسوند فایل مجاز نیست.");
        String key=UUID.randomUUID().toString();
        try {
            Files.createDirectories(uploadRoot);
            Path target=uploadRoot.resolve(key).normalize();
            if(!target.startsWith(uploadRoot)) throw new IllegalArgumentException("مسیر فایل نامعتبر است.");
            Files.copy(file.getInputStream(),target,StandardCopyOption.REPLACE_EXISTING);
            TicketAttachment saved=attachments.save(new TicketAttachment(ticket,actor,original,contentType,file.getSize(),key));
            activities.save(new TicketActivity(ticket,actor,"ATTACHMENT_ADDED","پیوست " + original + " اضافه شد."));
            return attachmentView(saved);
        } catch(IOException ex) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"ذخیره فایل انجام نشد."); }
    }

    @Transactional(readOnly = true)
    public List<AttachmentView> listAttachments(String ticketId, Authentication auth) {
        Ticket ticket=accessibleTicket(ticketId,auth);
        return attachments.findByTicket_IdOrderByCreatedAtAsc(ticket.getId()).stream().map(this::attachmentView).toList();
    }

    @Transactional(readOnly = true)
    public Download download(String ticketId,String attachmentId,Authentication auth) {
        accessibleTicket(ticketId,auth);
        TicketAttachment attachment=attachments.findByIdAndTicket_Id(attachmentId,ticketId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"پیوست پیدا نشد."));
        try {
            Path path=uploadRoot.resolve(attachment.getStorageKey()).normalize();
            if(!path.startsWith(uploadRoot) || !Files.isRegularFile(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"فایل موجود نیست.");
            return new Download(new UrlResource(path.toUri()),attachment.getOriginalName(),attachment.getContentType(),attachment.getSize());
        } catch(IOException ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND,"فایل موجود نیست."); }
    }

    @Transactional(readOnly = true)
    public List<ActivityView> listActivities(String ticketId, Authentication auth) {
        Ticket ticket=accessibleTicket(ticketId,auth);
        return activities.findByTicket_IdOrderByCreatedAtAsc(ticket.getId()).stream().map(a ->
                new ActivityView(a.getId(),a.getEventType(),a.getDetails(),userView(a.getActor()),a.getCreatedAt())).toList();
    }

    private Ticket accessibleTicket(String id,Authentication auth) {
        User actor=currentUser(auth);
        Ticket ticket=tickets.findDetailedById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"تیکت پیدا نشد."));
        if(actor.getRole()!=Role.ADMIN && actor.getRole()!=Role.AGENT && !ticket.getRequester().getId().equals(actor.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"به این تیکت دسترسی ندارید.");
        return ticket;
    }
    private User currentUser(Authentication auth) { return users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"کاربر احراز هویت‌شده پیدا نشد.")); }
    private UserView userView(User u){return new UserView(u.getId(),u.getFullName(),u.getEmail(),u.getRole().name());}
    private MessageView messageView(TicketMessage m){return new MessageView(m.getId(),m.getBody(),userView(m.getSender()),m.getCreatedAt());}
    private AttachmentView attachmentView(TicketAttachment a){return new AttachmentView(a.getId(),a.getOriginalName(),a.getContentType(),a.getSize(),userView(a.getUploadedBy()),a.getCreatedAt());}
    public record UserView(String id,String fullName,String email,String role){}
    public record MessageView(String id,String body,UserView sender,java.time.Instant createdAt){}
    public record AttachmentView(String id,String fileName,String contentType,long size,UserView uploadedBy,java.time.Instant createdAt){}
    public record ActivityView(String id,String eventType,String details,UserView actor,java.time.Instant createdAt){}
    public record Download(Resource resource,String fileName,String contentType,long size){}
}
