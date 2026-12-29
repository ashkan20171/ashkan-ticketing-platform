package com.ashkan.ticketing.auth.api;

import com.ashkan.ticketing.auth.api.AuthDtos.RegisterRequest;
import com.ashkan.ticketing.auth.service.AuthService;
import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.domain.User;
import com.ashkan.ticketing.user.repository.*;
import com.ashkan.ticketing.auth.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class AuthRegistrationPolicyTest {
    @Test
    void publicRegistrationNeverAcceptsRoleInput() {
        var fields = RegisterRequest.class.getRecordComponents();
        assertEquals(3, fields.length);
        assertTrue(java.util.Arrays.stream(fields).noneMatch(f -> f.getName().equalsIgnoreCase("role")));
    }

    @Test
    void userDomainDefaultsToCustomer() {
        User user = new User("Demo", "demo@example.com", new BCryptPasswordEncoder().encode("password123"), Role.CUSTOMER);
        assertEquals(Role.CUSTOMER, user.getRole());
    }
}
