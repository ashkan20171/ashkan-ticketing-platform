package com.ashkan.ticketing.notification.repository;
import com.ashkan.ticketing.notification.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;
public interface NotificationRepository extends JpaRepository<Notification,String>{
 Page<Notification> findByRecipient_IdOrderByCreatedAtDesc(String userId,Pageable pageable);
 Optional<Notification> findByIdAndRecipient_Id(String id,String userId);
 long countByRecipient_IdAndReadAtIsNull(String userId);
 @Modifying @Query("update Notification n set n.readAt=:now where n.recipient.id=:userId and n.readAt is null") int markAllRead(@Param("userId") String userId,@Param("now") Instant now);
}
