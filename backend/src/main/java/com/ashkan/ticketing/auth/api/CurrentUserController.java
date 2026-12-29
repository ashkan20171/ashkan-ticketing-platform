package com.ashkan.ticketing.auth.api;

import com.ashkan.ticketing.auth.api.AuthDtos.UserDto;
import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class CurrentUserController {
    private final UserRepository users;

    public CurrentUserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/me")
    public ApiResponse<UserDto> me(Authentication authentication) {
        var user = users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));
        return ApiResponse.success(new UserDto(user.getId(), user.getFullName(),
                user.getEmail(), user.getRole().name()));
    }
}
