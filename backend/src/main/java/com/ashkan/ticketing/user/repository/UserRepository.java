package com.ashkan.ticketing.user.repository;

import com.ashkan.ticketing.user.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRoleAndEnabledTrue(com.ashkan.ticketing.user.domain.Role role);
}
