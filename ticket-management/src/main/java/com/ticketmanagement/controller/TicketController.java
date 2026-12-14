
package com.ticketmanagement.controller;

import com.ticketmanagement.entity.Ticket;
import com.ticketmanagement.entity.UpdateStatusRequest;
import com.ticketmanagement.entity.ResolutionRequest;
import com.ticketmanagement.enums.TicketStatus;
import com.ticketmanagement.service.TicketService;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<Ticket> createTicket(
            @Valid @RequestBody Ticket ticket,
            Authentication authentication) {

        Ticket createdTicket = ticketService.createTicket(ticket, authentication);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(createdTicket);
    }

    @GetMapping("/my-tickets")
    public ResponseEntity<List<Ticket>> getMyTickets(
            Authentication authentication) {

        List<Ticket> tickets = ticketService.getMyTickets(authentication);

        return ResponseEntity.ok(tickets);
    }

    @GetMapping
    public ResponseEntity<List<Ticket>> getAllTickets(
            Authentication authentication) {

        List<Ticket> tickets = ticketService.getTicketsVisibleToUser(authentication);

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Ticket> getTicketById(
            @PathVariable Long id,
            Authentication authentication) {

        Ticket ticket = ticketService.getTicketById(id, authentication);

        return ResponseEntity.ok(ticket);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Ticket> updateTicket(
            @PathVariable Long id,
            @Valid @RequestBody Ticket ticket,
            Authentication authentication) {

        Ticket updatedTicket = ticketService.updateTicket(id, ticket, authentication);

        return ResponseEntity.ok(updatedTicket);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('AGENT')")
    public ResponseEntity<Ticket> updateTicketStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            Authentication authentication) {

        Ticket updatedTicket = ticketService.updateTicketStatus(
                id, request.getStatus(), authentication);

        return ResponseEntity.ok(updatedTicket);
    }

    @PatchMapping("/{id}/resolution")
    @PreAuthorize("hasAnyRole('AGENT')")
    public ResponseEntity<Ticket> addResolutionNotes(
            @PathVariable Long id,
            @Valid @RequestBody ResolutionRequest request,
            Authentication authentication) {

        Ticket updatedTicket = ticketService.addResolutionNotes(
                id, request.getResolutionNotes(), authentication);

        return ResponseEntity.ok(updatedTicket);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{ticketId}/assign/{agentId}")
    public ResponseEntity<Ticket> assignTicketToAgent(
            @PathVariable Long ticketId,
            @PathVariable Long agentId) {

        Ticket assignedTicket = ticketService.assignTicketToAgent(ticketId, agentId);

        return ResponseEntity.ok(assignedTicket);
    }

    @GetMapping("/my-assigned-tickets")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<List<Ticket>> getMyAssignedTickets(
            Authentication authentication) {

        List<Ticket> tickets = ticketService.getMyAssignedTickets(authentication);

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/search")
    public ResponseEntity<List<Ticket>> searchTickets(
            @RequestParam String title,
            Authentication authentication) {

        List<Ticket> tickets = ticketService.searchTicketsByTitle(title, authentication);

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Ticket>> getAllTicketsForAdmin() {

        List<Ticket> tickets = ticketService.getAllTickets();

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/page")
    public ResponseEntity<Page<Ticket>> getTicketsWithPagination(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) TicketStatus status,
            Authentication authentication) {

        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Ticket> tickets = ticketService.getAllTickets(
                pageable,
                authentication,
                title,
                status);

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/filter")
    public ResponseEntity<List<Ticket>> filterTickets(
            @RequestParam TicketStatus status,
            Authentication authentication) {

        List<Ticket> tickets = ticketService.filterTicketsByStatus(status, authentication);

        return ResponseEntity.ok(tickets);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTicket(@PathVariable Long id) {

        ticketService.deleteTicket(id);

        return ResponseEntity.noContent().build();
    }
}
