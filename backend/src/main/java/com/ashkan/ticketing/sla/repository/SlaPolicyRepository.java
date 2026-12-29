package com.ashkan.ticketing.sla.repository;
import com.ashkan.ticketing.sla.domain.SlaPolicy; import com.ashkan.ticketing.ticket.domain.TicketPriority; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface SlaPolicyRepository extends JpaRepository<SlaPolicy,String>{Optional<SlaPolicy> findByPriority(TicketPriority priority); List<SlaPolicy> findAllByOrderByPriorityAsc();}
