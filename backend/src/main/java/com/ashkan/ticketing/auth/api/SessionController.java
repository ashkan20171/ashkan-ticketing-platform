package com.ashkan.ticketing.auth.api;
import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.user.domain.RefreshToken;
import com.ashkan.ticketing.user.repository.RefreshTokenRepository;
import com.ashkan.ticketing.user.repository.UserRepository;
import com.ashkan.ticketing.security.service.SecurityAuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
@RestController @RequestMapping("/api/v1/auth/sessions")
public class SessionController {
 private final RefreshTokenRepository sessions; private final UserRepository users; private final SecurityAuditService audit; private final com.ashkan.ticketing.auth.service.AuthService authService;
 public SessionController(RefreshTokenRepository s,UserRepository u,SecurityAuditService a,com.ashkan.ticketing.auth.service.AuthService authService){sessions=s;users=u;audit=a;this.authService=authService;}
 @GetMapping public ApiResponse<List<SessionView>> list(Authentication auth){
  var user=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
  return ApiResponse.success(sessions.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
   .map(SessionView::from).toList());
 }
 @PostMapping("/revoke-all") public ApiResponse<Void> revokeAll(Authentication auth,HttpServletRequest request){
  var user=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
  authService.revokeAll(user.getId(),request);
  return ApiResponse.success(null);
 }
 @DeleteMapping("/{sessionId}") public ApiResponse<Void> revoke(@PathVariable String sessionId,Authentication auth,HttpServletRequest request){
  var user=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
  RefreshToken token=sessions.findByIdAndUserId(sessionId,user.getId()).orElseThrow(()->new IllegalArgumentException("نشست پیدا نشد."));
  token.revoke(); audit.record("SESSION_REVOKED",user.getEmail(),request,"Session "+sessionId+" revoked by account owner");
  return ApiResponse.success(null);
 }
 public record SessionView(String id,Instant createdAt,Instant expiresAt,boolean revoked,boolean expired,String ipAddress,String userAgent){
  static SessionView from(RefreshToken t){return new SessionView(t.getId(),t.getCreatedAt(),t.getExpiresAt(),t.isRevoked(),t.isExpired(),t.getIpAddress(),t.getUserAgent());}
 }
}
