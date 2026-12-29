package com.ashkan.ticketing.sla.repository;
import com.ashkan.ticketing.sla.domain.SlaEvent; import org.springframework.data.jpa.repository.JpaRepository;
public interface SlaEventRepository extends JpaRepository<SlaEvent,String>{boolean existsByTicketIdAndEventKey(String ticketId,String eventKey);}
