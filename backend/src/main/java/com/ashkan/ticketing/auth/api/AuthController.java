package com.ashkan.ticketing.auth.api;

import com.ashkan.ticketing.auth.api.AuthDtos.*;
import com.ashkan.ticketing.auth.service.AuthService;
import com.ashkan.ticketing.common.api.ApiResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String REFRESH_COOKIE = "ashkan_refresh";
    private final AuthService authService;
    private final boolean secureCookie;
    private final String sameSite;
    private final List<String> allowedOrigins;

    public AuthController(AuthService authService,
            @Value("${app.security.refresh-cookie-secure:false}") boolean secureCookie,
            @Value("${app.security.refresh-cookie-same-site:Lax}") String sameSite,
            @Value("${app.security.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String origins) {
        this.authService = authService;
        this.secureCookie = secureCookie;
        this.sameSite = sameSite;
        this.allowedOrigins = Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TokenResponse> register(@Valid @RequestBody RegisterRequest request,
            HttpServletRequest http, HttpServletResponse response) {
        requireTrustedOrigin(http);
        return ApiResponse.success(cookieResponse(authService.register(request, http), response));
    }

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest http, HttpServletResponse response) {
        requireTrustedOrigin(http);
        return ApiResponse.success(cookieResponse(authService.login(request, http), response));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@RequestBody(required = false) RefreshRequest request,
            HttpServletRequest http, HttpServletResponse response) {
        String cookieToken = cookieValue(http, REFRESH_COOKIE);
        String rawToken = cookieToken != null ? cookieToken : request == null ? null : request.refreshToken();
        if (cookieToken != null) requireTrustedOrigin(http);
        TokenResponse tokens = authService.refresh(rawToken, http);
        return ApiResponse.success(cookieResponse(tokens, response));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestBody(required = false) LogoutRequest request,
            HttpServletRequest http, HttpServletResponse response) {
        String cookieToken = cookieValue(http, REFRESH_COOKIE);
        if (cookieToken != null) requireTrustedOrigin(http);
        String rawToken = cookieToken != null ? cookieToken : request == null ? null : request.refreshToken();
        authService.logout(rawToken, http);
        clearCookie(response);
        return ApiResponse.success(null);
    }

    private TokenResponse cookieResponse(TokenResponse tokens, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, tokens.refreshToken())
                .httpOnly(true).secure(secureCookie).sameSite(sameSite)
                .path("/api/v1/auth").maxAge(Duration.ofDays(14)).build();
        response.addHeader("Set-Cookie", cookie.toString());
        // Refresh token is intentionally omitted from the JSON body.
        return new TokenResponse(tokens.accessToken(), null, tokens.tokenType(), tokens.expiresIn(), tokens.user());
    }

    private void clearCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true).secure(secureCookie).sameSite(sameSite)
                .path("/api/v1/auth").maxAge(Duration.ZERO).build();
        response.addHeader("Set-Cookie", cookie.toString());
    }

    private String cookieValue(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        return Arrays.stream(cookies).filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue).findFirst().orElse(null);
    }

    private void requireTrustedOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin == null || !allowedOrigins.contains(origin)) {
            throw new org.springframework.security.access.AccessDeniedException("Untrusted request origin");
        }
    }
}
