package com.ashkan.ticketing.user.repository;
import com.ashkan.ticketing.user.domain.UserAudit; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface UserAuditRepository extends JpaRepository<UserAudit,String>{List<UserAudit> findTop100ByTargetUserIdOrderByCreatedAtDesc(String targetUserId);}
