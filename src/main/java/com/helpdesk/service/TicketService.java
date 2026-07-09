package com.helpdesk.service;

import com.helpdesk.model.Ticket;
import com.helpdesk.model.User;
import com.helpdesk.repository.TicketRepository;
import com.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class TicketService {

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AIClassificationService aiClassificationService;

    @Transactional
    public synchronized Ticket createTicket(Ticket ticket) {
        // Generate a new ticket number sequentially
        ticket.setTicketNumber(generateNextTicketNumber());
        
        // Default values if not specified
        if (ticket.getStatus() == null) {
            ticket.setStatus("OPEN");
        }
        
        // Call AI Classification if priority, category, or assignedTeam is missing
        if (ticket.getCategory() == null || ticket.getPriority() == null || ticket.getAssignedTeam() == null) {
            AIClassificationService.ClassificationResult aiResult = aiClassificationService.analyze(ticket.getDescription());
            if (ticket.getCategory() == null) ticket.setCategory(aiResult.category);
            if (ticket.getPriority() == null) ticket.setPriority(aiResult.priority);
            if (ticket.getAssignedTeam() == null) ticket.setAssignedTeam(aiResult.assignedTeam);
        }

        return ticketRepository.save(ticket);
    }

    public List<Ticket> getTicketsByUserId(Long userId) {
        List<Ticket> tickets = ticketRepository.findByUserIdOrderByCreatedDateDesc(userId);
        populateUsernames(tickets);
        return tickets;
    }

    public List<Ticket> getAllTickets() {
        List<Ticket> tickets = ticketRepository.findAllByOrderByCreatedDateDesc();
        populateUsernames(tickets);
        return tickets;
    }

    public Optional<Ticket> getTicketById(Long id) {
        Optional<Ticket> ticketOpt = ticketRepository.findById(id);
        ticketOpt.ifPresent(ticket -> {
            userRepository.findById(ticket.getUserId())
                    .ifPresent(user -> ticket.setUsername(user.getUsername()));
        });
        return ticketOpt;
    }

    @Transactional
    public Ticket updateTicket(Ticket ticket) {
        return ticketRepository.save(ticket);
    }

    @Transactional
    public void deleteTicket(Long id) {
        ticketRepository.deleteById(id);
    }

    private void populateUsernames(List<Ticket> tickets) {
        for (Ticket ticket : tickets) {
            userRepository.findById(ticket.getUserId())
                    .ifPresent(user -> ticket.setUsername(user.getUsername()));
        }
    }

    private synchronized String generateNextTicketNumber() {
        Optional<Ticket> lastTicket = ticketRepository.findTopByOrderByIdDesc();
        if (lastTicket.isPresent()) {
            String numStr = lastTicket.get().getTicketNumber();
            try {
                int num = Integer.parseInt(numStr.replace("TKT-", ""));
                return "TKT-" + (num + 1);
            } catch (NumberFormatException e) {
                // fall back
            }
        }
        return "TKT-1001";
    }
}
