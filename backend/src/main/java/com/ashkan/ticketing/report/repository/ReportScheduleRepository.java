package com.ashkan.ticketing.report.repository;
import com.ashkan.ticketing.report.domain.ReportSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ReportScheduleRepository extends JpaRepository<ReportSchedule,String>{List<ReportSchedule> findByEnabledTrueOrderByCreatedAtAsc();}
