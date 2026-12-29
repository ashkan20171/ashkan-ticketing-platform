package com.ashkan.ticketing.report.repository;
import com.ashkan.ticketing.report.domain.ReportArchive;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ReportArchiveRepository extends JpaRepository<ReportArchive,String>{Page<ReportArchive> findAllByOrderByGeneratedAtDesc(Pageable pageable);}
