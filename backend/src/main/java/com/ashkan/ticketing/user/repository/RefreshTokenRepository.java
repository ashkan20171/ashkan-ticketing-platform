package com.ashkan.ticketing.user.repository;

import com.ashkan.ticketing.user.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    java.util.List<RefreshToken> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<RefreshToken> findByIdAndUserId(String id,String userId);
}
