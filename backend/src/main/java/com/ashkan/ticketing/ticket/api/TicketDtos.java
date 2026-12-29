package com.ashkan.ticketing.ticket.api;

import com.ashkan.ticketing.ticket.domain.*;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class TicketDtos {
    private TicketDtos() {}
    public record CreateRequest(@NotBlank @Size(max=180) String title,
                                @NotBlank @Size(max=10000) String description,
                                @NotNull TicketCategory category,
                                TicketPriority priority,
                                @Future Instant dueAt) {}
    public record UpdateRequest(@Size(min=3,max=180) String title,
                                @Size(min=5,max=10000) String description,
                                TicketCategory category, TicketPriority priority, TicketStatus status,
                                Instant dueAt) {}
    public record AssignRequest(@NotBlank String assigneeId) {}
    public record UserSummary(String id, String displayName, String email, String role) {}
    public record TicketResponse(String id, String title, String description, TicketCategory category,
                                 TicketStatus status, TicketPriority priority, UserSummary requester,
                                 UserSummary assignee, Instant dueAt, Instant createdAt, Instant updatedAt) {}
}
