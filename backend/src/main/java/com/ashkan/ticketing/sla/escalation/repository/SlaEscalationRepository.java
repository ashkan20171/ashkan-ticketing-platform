package com.ashkan.ticketing.sla.escalation.repository;
import com.ashkan.ticketing.sla.escalation.domain.SlaEscalation;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SlaEscalationRepository extends JpaRepository<SlaEscalation,String> {
 boolean existsByTicketIdAndLevel(String ticketId,int level);
}
