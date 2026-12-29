package com.ashkan.ticketing.bootstrap;

import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.domain.User;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class BootstrapAdminConfiguration {
    @Bean
    ApplicationRunner bootstrapAdmin(UserRepository users, PasswordEncoder encoder, Environment environment) {
        return args -> {
            String email = environment.getProperty("ASHKAN_BOOTSTRAP_ADMIN_EMAIL", "").trim();
            String password = environment.getProperty("ASHKAN_BOOTSTRAP_ADMIN_PASSWORD", "");
            String fullName = environment.getProperty("ASHKAN_BOOTSTRAP_ADMIN_NAME", "Ashkan Administrator").trim();
            if (email.isBlank() || password.isBlank()) return;
            if (password.length() < 12) throw new IllegalStateException("ASHKAN_BOOTSTRAP_ADMIN_PASSWORD must contain at least 12 characters.");
            if (!users.existsByEmailIgnoreCase(email)) {
                users.save(new User(fullName, email, encoder.encode(password), Role.ADMIN));
            }
        };
    }
}
