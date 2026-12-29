package com.ashkan.ticketing.workflow.repository;
import com.ashkan.ticketing.workflow.domain.WorkflowRule; import com.ashkan.ticketing.ticket.domain.TicketCategory; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface WorkflowRuleRepository extends JpaRepository<WorkflowRule,String>{Optional<WorkflowRule> findByCategoryAndEnabledTrue(TicketCategory category); List<WorkflowRule> findAllByOrderByCategoryAsc();}
