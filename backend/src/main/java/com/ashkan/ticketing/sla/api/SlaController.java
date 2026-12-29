package com.ashkan.ticketing.sla.api;
import com.ashkan.ticketing.common.api.ApiResponse; import com.ashkan.ticketing.sla.domain.SlaPolicy; import com.ashkan.ticketing.sla.service.SlaService; import com.ashkan.ticketing.ticket.domain.TicketPriority; import jakarta.validation.Valid; import jakarta.validation.constraints.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*; import java.time.Instant; import java.util.*;
@RestController @RequestMapping("/api/v1/sla")
public class SlaController {
 private final SlaService service; public SlaController(SlaService service){this.service=service;}
 @GetMapping("/policies") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<List<PolicyView>> policies(){return ApiResponse.success(service.policies().stream().map(PolicyView::from).toList());}
 @PutMapping("/policies/{id}") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<PolicyView> update(@PathVariable String id,@Valid @RequestBody PolicyUpdate r){return ApiResponse.success(PolicyView.from(service.update(id,r.firstResponseMinutes(),r.resolutionMinutes(),r.warningBeforeMinutes(),r.enabled())));}
 @GetMapping("/monitoring") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<SlaService.MonitorSettingsView> monitorSettings(){return ApiResponse.success(service.monitorSettings());}
 @PutMapping("/monitoring") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<SlaService.MonitorSettingsView> updateMonitoring(@Valid @RequestBody MonitorUpdate request){return ApiResponse.success(service.updateMonitorSettings(request.enabled()));}
 public record MonitorUpdate(boolean enabled){}
 @GetMapping("/status") @PreAuthorize("hasAnyRole('ADMIN','AGENT')") public ApiResponse<List<SlaService.SlaStatus>> status(){service.policies();return ApiResponse.success(service.status());}
 public record PolicyUpdate(@Min(1) @Max(10080) int firstResponseMinutes,@Min(1) @Max(43200) int resolutionMinutes,@Min(0) @Max(10080) int warningBeforeMinutes,boolean enabled){}
 public record PolicyView(String id,TicketPriority priority,int firstResponseMinutes,int resolutionMinutes,int warningBeforeMinutes,boolean enabled,Instant updatedAt){static PolicyView from(SlaPolicy p){return new PolicyView(p.getId(),p.getPriority(),p.getFirstResponseMinutes(),p.getResolutionMinutes(),p.getWarningBeforeMinutes(),p.isEnabled(),p.getUpdatedAt());}}
}
