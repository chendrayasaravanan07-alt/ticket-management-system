package com.ticketmanagement.repository;

import com.ticketmanagement.entity.Ticket;
import com.ticketmanagement.enums.TicketStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByTitleContainingIgnoreCase(String title);

    List<Ticket> findByStatus(TicketStatus status);

    List<Ticket> findByCreatedBy_Id(Long userId);

    List<Ticket> findByAssignedAgent_Id(Long agentId);

    Page<Ticket> findByTitleContainingIgnoreCaseAndStatus(
            String title,
            TicketStatus status,
            Pageable pageable);
}
