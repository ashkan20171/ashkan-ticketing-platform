package com.ashkan.ticketing.report.repository;
import com.ashkan.ticketing.report.domain.ReportDeliveryAttempt;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ReportDeliveryAttemptRepository extends JpaRepository<ReportDeliveryAttempt,String> {
 Page<ReportDeliveryAttempt> findAllByOrderByAttemptedAtDesc(Pageable pageable);
 long countByStatus(ReportDeliveryAttempt.Status status);
}
