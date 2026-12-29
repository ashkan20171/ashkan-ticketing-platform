package com.ashkan.ticketing.auth.service;

import com.ashkan.ticketing.auth.api.AuthDtos.*;
import com.ashkan.ticketing.auth.security.JwtService;
import com.ashkan.ticketing.security.service.SecurityAuditService;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Service
public class AuthService {
    private static final long REFRESH_TTL_SECONDS = 60L * 60 * 24 * 14;
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SecurityAuditService securityAudit;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService, SecurityAuditService securityAudit) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.securityAudit = securityAudit;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request, HttpServletRequest http) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            securityAudit.record("REGISTER_REJECTED", email, http, "Email already registered");
            throw new IllegalArgumentException("این ایمیل قبلاً ثبت شده است.");
        }
        User user = users.save(new User(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), Role.CUSTOMER));
        securityAudit.record("REGISTER_SUCCESS", email, http, "Customer account created");
        return issueTokens(user, http);
    }

    @Transactional(noRollbackFor = AuthenticationException.class)
    public TokenResponse login(LoginRequest request, HttpServletRequest http) {
        String email = request.email().trim().toLowerCase();
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (user.isTemporarilyLocked()) {
            securityAudit.record("LOGIN_BLOCKED", email, http, "Temporary account lock active");
            throw new LockedException("Account temporarily locked. Try again later.");
        }
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (AuthenticationException ex) {
            user.registerFailedLogin(5, 15);
            securityAudit.record("LOGIN_FAILED", email, http, "Authentication rejected");
            throw ex;
        }
        user.resetFailedLogins();
        if (!user.isEnabled()) {
            securityAudit.record("LOGIN_FAILED", email, http, "Disabled account");
            throw new DisabledException("Account is disabled");
        }
        securityAudit.record("LOGIN_SUCCESS", email, http, "Login successful");
        return issueTokens(user, http);
    }

    @Transactional
    public TokenResponse refresh(String rawToken, HttpServletRequest http) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadCredentialsException("Refresh token is required");
        }
        RefreshToken stored = refreshTokens.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (stored.isRevoked() || stored.isExpired() || !stored.getUser().isEnabled()) {
            securityAudit.record("REFRESH_REJECTED", stored.getUser().getEmail(), http,
                    "Expired, revoked, or disabled refresh token");
            throw new BadCredentialsException("Refresh token expired or revoked");
        }
        stored.revoke();
        securityAudit.record("TOKEN_REFRESH", stored.getUser().getEmail(), http, "Refresh token rotated");
        return issueTokens(stored.getUser(), http);
    }

    @Transactional
    public void logout(String rawToken, HttpServletRequest http) {
        if (rawToken == null || rawToken.isBlank()) return;
        refreshTokens.findByTokenHash(sha256(rawToken)).ifPresent(token -> {
            token.revoke();
            securityAudit.record("LOGOUT", token.getUser().getEmail(), http, "Refresh session revoked");
        });
    }

    @Transactional
    public void revokeAll(String userId, HttpServletRequest http) {
        users.findById(userId).ifPresent(user -> {
            refreshTokens.findByUserIdOrderByCreatedAtDesc(userId).forEach(RefreshToken::revoke);
            securityAudit.record("LOGOUT_ALL", user.getEmail(), http, "All refresh sessions revoked");
        });
    }

    private TokenResponse issueTokens(User user, HttpServletRequest http) {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(user, sha256(rawRefreshToken),
                Instant.now().plusSeconds(REFRESH_TTL_SECONDS),
                http == null ? null : http.getRemoteAddr(),
                http == null ? null : http.getHeader("User-Agent")));
        return new TokenResponse(jwtService.generate(user), rawRefreshToken, "Bearer",
                jwtService.getExpirationSeconds(),
                new UserDto(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name()));
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
