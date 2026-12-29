package com.ashkan.ticketing.report.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.report.domain.ReportDeliveryAttempt;
import com.ashkan.ticketing.report.repository.ReportDeliveryAttemptRepository;
import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reports/operations")
public class ReportOperationsController {
    private final ReportDeliveryAttemptRepository attempts;
    private final UserRepository users;
    public ReportOperationsController(ReportDeliveryAttemptRepository attempts, UserRepository users) { this.attempts=attempts; this.users=users; }
    @GetMapping("/deliveries")
    public ApiResponse<List<DeliveryView>> deliveries(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="25") int size, Authentication authentication) {
        requireAdmin(authentication);
        var result=attempts.findAllByOrderByAttemptedAtDesc(PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size))));
        return ApiResponse.success(result.getContent().stream().map(DeliveryView::from).toList());
    }
    @GetMapping("/summary")
    public ApiResponse<OperationsSummary> summary(Authentication authentication) {
        requireAdmin(authentication);
        return ApiResponse.success(new OperationsSummary(attempts.count(),attempts.countByStatus(ReportDeliveryAttempt.Status.SUCCESS),attempts.countByStatus(ReportDeliveryAttempt.Status.FAILED)));
    }
    private void requireAdmin(Authentication a) {
        if(a==null || users.findByEmailIgnoreCase(a.getName()).map(u->u.getRole()!=Role.ADMIN).orElse(true)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    public record DeliveryView(String id,String scheduleId,String recipientEmail,String status,String archiveId,String errorMessage,String attemptedAt,long durationMs) {
        static DeliveryView from(ReportDeliveryAttempt x){return new DeliveryView(x.getId(),x.getScheduleId(),x.getRecipientEmail(),x.getStatus().name(),x.getArchiveId(),x.getErrorMessage(),x.getAttemptedAt().toString(),x.getDurationMs());}
    }
    public record OperationsSummary(long total,long successful,long failed) {}
}
