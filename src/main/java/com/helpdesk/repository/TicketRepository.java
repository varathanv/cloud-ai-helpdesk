package com.helpdesk.repository;

import com.helpdesk.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByUserIdOrderByCreatedDateDesc(Long userId);
    List<Ticket> findAllByOrderByCreatedDateDesc();
    long countByStatus(String status);
    long countByPriority(String priority);
    Optional<Ticket> findTopByOrderByIdDesc();
}
