package com.ashkan.ticketing.ticket.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.ticket.api.TicketDtos.*;
import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {
    private final TicketService service;
    public TicketController(TicketService service) { this.service = service; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TicketResponse> create(@Valid @RequestBody CreateRequest request, Authentication auth) {
        return ApiResponse.success(service.create(request, auth));
    }
    @GetMapping
    public ApiResponse<java.util.List<TicketResponse>> list(Authentication auth,
            @RequestParam(required=false) TicketStatus status, @RequestParam(required=false) TicketPriority priority,
            @RequestParam(required=false) TicketCategory category, @RequestParam(required=false) String q,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
            @RequestParam(defaultValue="createdAt") String sort) {
        Page<TicketResponse> result = service.list(auth, status, priority, category, q, page, size, sort);
        return ApiResponse.success(result.getContent(), new ApiResponse.Meta(result.getNumber(), result.getSize(), result.getTotalElements()));
    }
    @GetMapping("/{id}") public ApiResponse<TicketResponse> get(@PathVariable String id, Authentication auth) {
        return ApiResponse.success(service.get(id, auth));
    }
    @PatchMapping("/{id}") public ApiResponse<TicketResponse> update(@PathVariable String id,
            @Valid @RequestBody UpdateRequest request, Authentication auth) {
        return ApiResponse.success(service.update(id, request, auth));
    }
    @PutMapping("/{id}/assignee") public ApiResponse<TicketResponse> assign(@PathVariable String id,
            @Valid @RequestBody AssignRequest request, Authentication auth) {
        return ApiResponse.success(service.assign(id, request, auth));
    }
}
