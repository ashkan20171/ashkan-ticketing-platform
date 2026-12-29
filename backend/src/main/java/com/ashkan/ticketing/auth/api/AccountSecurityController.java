package com.ashkan.ticketing.auth.api;
import com.ashkan.ticketing.auth.api.AuthDtos.*;
import com.ashkan.ticketing.auth.service.AccountSecurityService;
import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.security.repository.SecurityEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/auth")
public class AccountSecurityController {
 private final AccountSecurityService service;private final SecurityEventRepository events;
 public AccountSecurityController(AccountSecurityService service,SecurityEventRepository events){this.service=service;this.events=events;}
 @PostMapping("/change-password") public ApiResponse<Void> change(@Valid @RequestBody ChangePasswordRequest body,Authentication auth,HttpServletRequest http){service.changePassword(auth.getName(),body,http);return ApiResponse.success(null);}
 @PostMapping("/forgot-password") public ApiResponse<Void> forgot(@Valid @RequestBody ForgotPasswordRequest body,HttpServletRequest http){service.requestReset(body.email(),http);return ApiResponse.success(null);}
 @PostMapping("/reset-password") public ApiResponse<Void> reset(@Valid @RequestBody ResetPasswordRequest body,HttpServletRequest http){service.resetPassword(body,http);return ApiResponse.success(null);}
 @GetMapping("/security-events") public ApiResponse<?> history(Authentication auth){return ApiResponse.success(events.findTop50ByEmailOrderByCreatedAtDesc(auth.getName()).stream().map(e->new SecurityEventDto(e.getEventType(),e.getIpAddress(),e.getUserAgent(),e.getDetails(),e.getCreatedAt())).toList());}
}
