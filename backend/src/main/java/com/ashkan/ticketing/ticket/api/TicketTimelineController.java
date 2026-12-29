package com.ashkan.ticketing.ticket.api;
import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.conversation.service.ConversationService;
import com.ashkan.ticketing.ticket.domain.TicketStatusTransition;
import com.ashkan.ticketing.ticket.repository.TicketStatusTransitionRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/timeline")
public class TicketTimelineController {
 private final ConversationService conversations; private final TicketStatusTransitionRepository transitions;
 public TicketTimelineController(ConversationService c,TicketStatusTransitionRepository t){conversations=c;transitions=t;}
 @GetMapping
 public ApiResponse<List<ConversationService.ActivityView>> activities(@PathVariable String ticketId,Authentication auth){
   return ApiResponse.success(conversations.listActivities(ticketId,auth));
 }
 @GetMapping("/status")
 @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
 public ApiResponse<List<StatusTransitionView>> statusHistory(@PathVariable String ticketId){
   return ApiResponse.success(transitions.findByTicketIdOrderByChangedAtAsc(ticketId).stream()
     .map(x->new StatusTransitionView(x.getId(),x.getFromStatus()==null?null:x.getFromStatus().name(),x.getToStatus().name(),
       x.getActor().getFullName(),x.getActor().getEmail(),x.getChangedAt())).toList());
 }
 public record StatusTransitionView(String id,String fromStatus,String toStatus,String actorName,String actorEmail,java.time.Instant changedAt){}
}
