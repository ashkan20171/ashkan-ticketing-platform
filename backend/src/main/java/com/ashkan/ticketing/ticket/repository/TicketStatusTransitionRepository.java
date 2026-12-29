package com.ashkan.ticketing.ticket.repository;
import com.ashkan.ticketing.ticket.domain.TicketStatusTransition;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TicketStatusTransitionRepository extends JpaRepository<TicketStatusTransition,String> {
 List<TicketStatusTransition> findByTicketIdOrderByChangedAtAsc(String ticketId);
}
