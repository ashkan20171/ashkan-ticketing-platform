package com.ashkan.ticketing.conversation.repository;
import com.ashkan.ticketing.conversation.domain.TicketMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
public interface TicketMessageRepository extends JpaRepository<TicketMessage,String> {
 List<TicketMessage> findByTicket_IdOrderByCreatedAtAsc(String ticketId);
 List<TicketMessage> findByCreatedAtBetween(Instant from, Instant to);
}
