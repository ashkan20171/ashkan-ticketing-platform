package com.ashkan.ticketing.conversation.repository;
import com.ashkan.ticketing.conversation.domain.TicketAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment,String> {
 List<TicketAttachment> findByTicket_IdOrderByCreatedAtAsc(String ticketId);
 Optional<TicketAttachment> findByIdAndTicket_Id(String id,String ticketId);
}
