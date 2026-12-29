package com.ashkan.ticketing.security.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.security.domain.SecurityEvent;
import com.ashkan.ticketing.security.repository.SecurityEventRepository;
import com.ashkan.ticketing.security.service.SecurityAuditService;
import com.ashkan.ticketing.user.domain.User;
import com.ashkan.ticketing.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/security")
@PreAuthorize("hasRole('ADMIN')")
public class SecurityAdminController {
    private final SecurityEventRepository events;
    private final UserRepository users;
    private final SecurityAuditService audit;

    public SecurityAdminController(SecurityEventRepository events, UserRepository users, SecurityAuditService audit) {
        this.events = events; this.users = users; this.audit = audit;
    }

    @GetMapping("/events")
    public ApiResponse<?> events(@RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="30") int size) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("صفحه‌بندی نامعتبر است.");
        return ApiResponse.success(events.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size)));
    }

    @GetMapping("/summary")
    @Transactional(readOnly = true)
    public ApiResponse<SecuritySummary> summary() {
        Instant since = Instant.now().minusSeconds(86400);
        long failures = events.countByEventTypeAndCreatedAtAfter("LOGIN_FAILED", since);
        long successes = events.countByEventTypeAndCreatedAtAfter("LOGIN_SUCCESS", since);
        long blocked = events.countByEventTypeAndCreatedAtAfter("LOGIN_BLOCKED", since);
        long revoked = events.countByEventTypeAndCreatedAtAfter("SESSION_REVOKED", since);
        long locked = users.findAll().stream().filter(User::isTemporarilyLocked).count();
        List<SecurityEvent> failed = events.findTop200ByEventTypeAndCreatedAtAfterOrderByCreatedAtDesc("LOGIN_FAILED", since);
        Map<String, Long> ipCounts = failed.stream().filter(e -> e.getIpAddress() != null && !e.getIpAddress().isBlank())
                .collect(Collectors.groupingBy(SecurityEvent::getIpAddress, Collectors.counting()));
        List<SuspiciousIp> suspicious = ipCounts.entrySet().stream().filter(e -> e.getValue() >= 5)
                .sorted(Map.Entry.<String,Long>comparingByValue().reversed()).limit(10)
                .map(e -> new SuspiciousIp(e.getKey(), e.getValue())).toList();
        return ApiResponse.success(new SecuritySummary(failures, successes, blocked, revoked, locked, suspicious));
    }

    @GetMapping("/locked-accounts")
    @Transactional(readOnly = true)
    public ApiResponse<List<LockedAccount>> lockedAccounts() {
        Instant now = Instant.now();
        return ApiResponse.success(users.findAll().stream().filter(User::isTemporarilyLocked)
                .map(u -> new LockedAccount(u.getId(), u.getFullName(), u.getEmail(), u.getLockedUntil()))
                .sorted(Comparator.comparing(LockedAccount::lockedUntil)).toList());
    }

    @PostMapping("/users/{userId}/unlock")
    @Transactional
    public ApiResponse<Void> unlock(@PathVariable String userId, Authentication actor, HttpServletRequest request) {
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "کاربر پیدا نشد."));
        user.resetFailedLogins();
        audit.record("ADMIN_ACCOUNT_UNLOCKED", user.getEmail(), request, "Account unlocked by " + actor.getName());
        return ApiResponse.success(null);
    }

    public record SecuritySummary(long loginFailuresLast24h, long successfulLoginsLast24h,
                                  long blockedLoginsLast24h, long sessionRevocationsLast24h,
                                  long currentlyLockedAccounts, List<SuspiciousIp> suspiciousIps) {}
    public record SuspiciousIp(String ipAddress, long failedAttempts) {}
    public record LockedAccount(String id, String fullName, String email, Instant lockedUntil) {}
}
