package com.ashkan.ticketing.ticket.repository;

import com.ashkan.ticketing.ticket.domain.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.time.Instant;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, String> {
    @Query("select t from Ticket t join t.requester r left join t.assignee a where " +
            "(:requesterId is null or r.id = :requesterId) and " +
            "(:assigneeId is null or a.id = :assigneeId) and " +
            "(:status is null or t.status = :status) and " +
            "(:priority is null or t.priority = :priority) and " +
            "(:category is null or t.category = :category) and " +
            "(:q is null or lower(t.title) like lower(concat('%', :q, '%')) or lower(t.description) like lower(concat('%', :q, '%')))")
    Page<Ticket> search(@Param("requesterId") String requesterId, @Param("assigneeId") String assigneeId,
                        @Param("status") TicketStatus status, @Param("priority") TicketPriority priority,
                        @Param("category") TicketCategory category, @Param("q") String q, Pageable pageable);

    long countByAssignee_IdAndStatusNotIn(String assigneeId, java.util.Collection<TicketStatus> statuses);

    List<Ticket> findByCreatedAtBetween(Instant from, Instant to);

    List<Ticket> findByDueAtBeforeAndStatusNotIn(Instant now, java.util.Collection<TicketStatus> terminalStatuses);

    @Query("select t from Ticket t join fetch t.requester left join fetch t.assignee where t.id = :id")
    Optional<Ticket> findDetailedById(@Param("id") String id);
}
