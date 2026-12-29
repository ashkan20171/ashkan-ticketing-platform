package com.ashkan.ticketing.ticket.service;

import com.ashkan.ticketing.ticket.api.TicketDtos.*;
import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.ashkan.ticketing.workflow.service.WorkflowService;
import com.ashkan.ticketing.ticket.repository.TicketStatusTransitionRepository;
import com.ashkan.ticketing.ticket.domain.TicketStatusTransition;
import com.ashkan.ticketing.conversation.repository.TicketActivityRepository;
import com.ashkan.ticketing.conversation.domain.TicketActivity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {
    private final TicketRepository tickets;
    private final UserRepository users;
    private final WorkflowService workflow;
    private final TicketStatusTransitionRepository statusHistory;
    private final TicketActivityRepository activities;
    public TicketService(TicketRepository tickets, UserRepository users) { this(tickets, users, null, null, null); }
    @Autowired
    public TicketService(TicketRepository tickets, UserRepository users, WorkflowService workflow,
                         TicketStatusTransitionRepository statusHistory, TicketActivityRepository activities) {
        this.tickets = tickets; this.users = users; this.workflow = workflow;
        this.statusHistory = statusHistory; this.activities = activities;
    }

    private void audit(Ticket ticket, User actor, String type, String details) {
        if (activities != null) activities.save(new TicketActivity(ticket, actor, type, details));
    }
    private void recordStatus(Ticket ticket, TicketStatus previous, TicketStatus next, User actor) {
        if (next != null && next != previous) {
            if (statusHistory != null) statusHistory.save(new TicketStatusTransition(ticket.getId(), previous, next, actor));
            audit(ticket, actor, "STATUS_CHANGED", "وضعیت از " + previous + " به " + next + " تغییر کرد.");
        }
    }

    @Transactional
    public TicketResponse create(CreateRequest request, Authentication auth) {
        User actor = currentUser(auth);
        Ticket ticket = tickets.save(new Ticket(request.title().trim(), request.description().trim(), request.category(),
                request.priority(), actor, request.dueAt()));
        if (workflow != null) workflow.applyOnCreate(ticket);
        return toResponse(tickets.save(ticket));
    }

    @Transactional(readOnly = true)
    public Page<TicketResponse> list(Authentication auth, TicketStatus status, TicketPriority priority,
                                     TicketCategory category, String q, int page, int size, String sort) {
        User actor = currentUser(auth);
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("page یا size معتبر نیست.");
        String sortField = switch (sort == null ? "createdAt" : sort) {
            case "createdAt", "updatedAt", "priority", "status", "title" -> sort == null ? "createdAt" : sort;
            default -> throw new IllegalArgumentException("مرتب‌سازی انتخاب‌شده پشتیبانی نمی‌شود.");
        };
        Sort.Direction direction = Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));
        boolean staff = isStaff(actor);
        Page<Ticket> result = tickets.search(staff ? null : actor.getId(), null, status, priority, category,
                q == null || q.isBlank() ? null : q.trim(), pageable);
        return result.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public TicketResponse get(String id, Authentication auth) {
        User actor = currentUser(auth);
        Ticket ticket = find(id);
        ensureCanView(ticket, actor);
        return toResponse(ticket);
    }

    @Transactional
    public TicketResponse update(String id, UpdateRequest request, Authentication auth) {
        User actor = currentUser(auth);
        Ticket ticket = find(id);
        boolean staff = isStaff(actor);
        ensureCanView(ticket, actor);
        if (!staff && ticket.getStatus() != TicketStatus.NEW && ticket.getStatus() != TicketStatus.OPEN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "این تیکت پس از شروع رسیدگی قابل ویرایش نیست.");
        String oldTitle = ticket.getTitle();
        TicketPriority oldPriority = ticket.getPriority();
        TicketStatus oldStatus = ticket.getStatus();
        ticket.updateContent(request.title() == null ? null : request.title().trim(),
                request.description() == null ? null : request.description().trim(), request.category());
        if (staff) {
            if (workflow != null) workflow.validateTransition(ticket.getStatus(), request.status(), actor.getRole());
            ticket.changePriority(request.priority());
            ticket.changeStatus(request.status());
            ticket.changeDueAt(request.dueAt());
            recordStatus(ticket, oldStatus, request.status(), actor);
            if (request.priority() != null && request.priority() != oldPriority)
                audit(ticket, actor, "PRIORITY_CHANGED", "اولویت از " + oldPriority + " به " + request.priority() + " تغییر کرد.");
            if (request.title() != null && !request.title().trim().equals(oldTitle))
                audit(ticket, actor, "TICKET_UPDATED", "عنوان تیکت ویرایش شد.");
        } else if (request.priority() != null || request.status() != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "مشتری اجازه تغییر اولویت یا وضعیت را ندارد.");
        }
        return toResponse(ticket);
    }

    @Transactional
    public TicketResponse assign(String id, AssignRequest request, Authentication auth) {
        User actor = currentUser(auth);
        requireStaff(actor);
        Ticket ticket = find(id);
        User assignee = users.findById(request.assigneeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "کارشناس پیدا نشد."));
        if (assignee.getRole() != Role.AGENT && assignee.getRole() != Role.ADMIN)
            throw new IllegalArgumentException("تیکت فقط به کارشناس یا مدیر قابل ارجاع است.");
        User previousAssignee = ticket.getAssignee();
        TicketStatus previousStatus = ticket.getStatus();
        ticket.assign(assignee);
        audit(ticket, actor, "ASSIGNEE_CHANGED", "مسئول تیکت به " + assignee.getFullName() + " تغییر کرد.");
        if (previousStatus == TicketStatus.NEW) {
            ticket.changeStatus(TicketStatus.OPEN);
            recordStatus(ticket, previousStatus, TicketStatus.OPEN, actor);
        }
        return toResponse(ticket);
    }

    private User currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "کاربر احراز هویت‌شده پیدا نشد."));
    }
    private Ticket find(String id) { return tickets.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "تیکت پیدا نشد.")); }
    private boolean isStaff(User user) { return user.getRole() == Role.ADMIN || user.getRole() == Role.AGENT; }
    private void requireStaff(User user) { if (!isStaff(user)) throw new ResponseStatusException(HttpStatus.FORBIDDEN); }
    private void ensureCanView(Ticket ticket, User actor) {
        if (!isStaff(actor) && !ticket.getRequester().getId().equals(actor.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "به این تیکت دسترسی ندارید.");
    }
    private TicketResponse toResponse(Ticket t) {
        return new TicketResponse(t.getId(), t.getTitle(), t.getDescription(), t.getCategory(), t.getStatus(), t.getPriority(),
                summary(t.getRequester()), t.getAssignee() == null ? null : summary(t.getAssignee()),
                t.getDueAt(), t.getCreatedAt(), t.getUpdatedAt());
    }
    private UserSummary summary(User u) { return new UserSummary(u.getId(), u.getFullName(), u.getEmail(), u.getRole().name()); }
}
