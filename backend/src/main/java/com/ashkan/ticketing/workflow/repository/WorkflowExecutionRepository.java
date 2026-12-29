package com.ashkan.ticketing.workflow.repository;

import com.ashkan.ticketing.workflow.domain.WorkflowExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface WorkflowExecutionRepository extends JpaRepository<WorkflowExecution,String> {
    List<WorkflowExecution> findTop100ByTicketIdOrderByCreatedAtDesc(String ticketId);
    Page<WorkflowExecution> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
