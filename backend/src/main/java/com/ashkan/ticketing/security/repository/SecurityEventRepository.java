package com.ashkan.ticketing.security.repository;
import com.ashkan.ticketing.security.domain.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import java.time.Instant;
public interface SecurityEventRepository extends JpaRepository<SecurityEvent,String> {
 Page<SecurityEvent> findAllByOrderByCreatedAtDesc(Pageable pageable);
 long countByEventTypeAndCreatedAtAfter(String eventType,Instant after);
 java.util.List<SecurityEvent> findTop200ByEventTypeAndCreatedAtAfterOrderByCreatedAtDesc(String eventType, Instant after);
}
