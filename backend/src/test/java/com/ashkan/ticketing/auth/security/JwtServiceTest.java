package com.ashkan.ticketing.auth.security;

import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.domain.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "change-this-development-secret-to-a-secure-32-byte-value";

    @Test
    void createsAndParsesSignedToken() {
        JwtService service = new JwtService(SECRET, 900);
        User user = new User("Test User", "test@example.com", "hash", Role.CUSTOMER);
        String token = service.generate(user);
        assertEquals(user.getId(), service.extractSubject(token));
        assertTrue(service.isValid(token, user));
    }

    @Test
    void rejectsShortSigningSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 900));
    }
}
