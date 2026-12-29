package com.skyaddition.repository;

import com.skyaddition.model.SupportTicket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
    Optional<SupportTicket> findByTicketCodeIgnoreCase(String ticketCode);
    boolean existsByTicketCodeIgnoreCase(String ticketCode);
    List<SupportTicket> findAllByOrderByUpdatedAtDesc();
}
