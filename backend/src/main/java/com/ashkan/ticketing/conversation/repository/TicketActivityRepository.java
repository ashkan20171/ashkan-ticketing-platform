package com.ashkan.ticketing.conversation.repository;
import com.ashkan.ticketing.conversation.domain.TicketActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TicketActivityRepository extends JpaRepository<TicketActivity,String> {
 List<TicketActivity> findByTicket_IdOrderByCreatedAtAsc(String ticketId);
}
