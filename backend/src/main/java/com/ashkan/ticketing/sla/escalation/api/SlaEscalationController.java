package com.ashkan.ticketing.sla.escalation.api;
import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.sla.escalation.repository.SlaEscalationRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/sla/escalations")
public class SlaEscalationController {
 private final SlaEscalationRepository repository;
 public SlaEscalationController(SlaEscalationRepository repository){this.repository=repository;}
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
 public ApiResponse<List<?>> list(){return ApiResponse.success(repository.findAll());}
}
