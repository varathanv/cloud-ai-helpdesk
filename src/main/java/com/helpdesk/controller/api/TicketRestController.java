package com.helpdesk.controller.api;

import com.helpdesk.model.Ticket;
import com.helpdesk.model.User;
import com.helpdesk.repository.UserRepository;
import com.helpdesk.service.AIClassificationService;
import com.helpdesk.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/tickets")
public class TicketRestController {

    @Autowired
    private TicketService ticketService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AIClassificationService aiClassificationService;

    @GetMapping
    public ResponseEntity<List<Ticket>> getAllTickets() {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (currentUser.getRole().equals("ADMIN")) {
            return ResponseEntity.ok(ticketService.getAllTickets());
        } else {
            return ResponseEntity.ok(ticketService.getTicketsByUserId(currentUser.getId()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Ticket> getTicketById(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Optional<Ticket> ticketOpt = ticketService.getTicketById(id);
        if (ticketOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Ticket ticket = ticketOpt.get();
        if (currentUser.getRole().equals("ADMIN") || ticket.getUserId().equals(currentUser.getId())) {
            return ResponseEntity.ok(ticket);
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @PostMapping
    public ResponseEntity<Ticket> createTicket(@Valid @RequestBody Ticket ticket) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Set owner as current user
        ticket.setUserId(currentUser.getId());
        ticket.setUsername(currentUser.getUsername());

        Ticket savedTicket = ticketService.createTicket(ticket);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedTicket);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Ticket> updateTicket(@PathVariable Long id, @RequestBody Ticket ticketDetails) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Optional<Ticket> ticketOpt = ticketService.getTicketById(id);
        if (ticketOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Ticket ticket = ticketOpt.get();

        // Security check: Employees can only update their own tickets
        if (!currentUser.getRole().equals("ADMIN") && !ticket.getUserId().equals(currentUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        // Apply updates
        if (ticketDetails.getDescription() != null) ticket.setDescription(ticketDetails.getDescription());
        if (ticketDetails.getCategory() != null) ticket.setCategory(ticketDetails.getCategory());
        if (ticketDetails.getPriority() != null) ticket.setPriority(ticketDetails.getPriority());
        if (ticketDetails.getStatus() != null) ticket.setStatus(ticketDetails.getStatus());
        if (ticketDetails.getAssignedTeam() != null) ticket.setAssignedTeam(ticketDetails.getAssignedTeam());

        Ticket updatedTicket = ticketService.updateTicket(ticket);
        return ResponseEntity.ok(updatedTicket);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTicket(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Only ADMIN can delete tickets
        if (!currentUser.getRole().equals("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied. Only admins can delete tickets.");
        }

        Optional<Ticket> ticket = ticketService.getTicketById(id);
        if (ticket.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        ticketService.deleteTicket(id);
        return ResponseEntity.ok("Ticket deleted successfully.");
    }

    @PostMapping("/analyze")
    public ResponseEntity<AIClassificationService.ClassificationResult> analyzeTicketDescription(@RequestBody Map<String, String> payload) {
        String description = payload.get("description");
        AIClassificationService.ClassificationResult result = aiClassificationService.analyze(description);
        return ResponseEntity.ok(result);
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        String username = authentication.getName();
        return userRepository.findByUsername(username).orElse(null);
    }
}
