
package com.ticketmanagement.service;

import com.ticketmanagement.entity.ITAgent;
import com.ticketmanagement.entity.Ticket;
import com.ticketmanagement.entity.User;
import com.ticketmanagement.entity.ResolutionRequest;

import com.ticketmanagement.enums.TicketStatus;
import com.ticketmanagement.enums.Role;

import com.ticketmanagement.exception.ITAgentNotFoundException;
import com.ticketmanagement.exception.TicketNotFoundException;

import com.ticketmanagement.repository.ITAgentRepository;
import com.ticketmanagement.repository.TicketRepository;
import com.ticketmanagement.repository.UserRepository;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

import org.springframework.stereotype.Service;

@Service
public class TicketService {

        private final TicketRepository ticketRepository;
        private final ITAgentRepository itAgentRepository;
        private final UserRepository userRepository;

        public TicketService(
                        TicketRepository ticketRepository,
                        ITAgentRepository itAgentRepository,
                        UserRepository userRepository) {

                this.ticketRepository = ticketRepository;
                this.itAgentRepository = itAgentRepository;
                this.userRepository = userRepository;
        }

        // CREATE TICKET
        public Ticket createTicket(
                        Ticket ticket,
                        Authentication authentication) {

                String email = authentication.getName();

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                ticket.setCreatedBy(user);

                return ticketRepository.save(ticket);
        }

        // GET ALL TICKETS - ADMIN
        public List<Ticket> getAllTickets() {
                return ticketRepository.findAll();
        }

        // GET TICKET BY ID - ROLE AND OWNERSHIP CHECK
        public Ticket getTicketById(
                        Long id,
                        Authentication authentication) {

                Ticket ticket = ticketRepository.findById(id)
                                .orElseThrow(() -> new TicketNotFoundException(
                                                "Ticket not found with ID: " + id));

                String email = authentication.getName();

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                // ADMIN can access every ticket
                if (user.getRole() == Role.ADMIN) {
                        return ticket;
                }

                // USER can access only tickets created by them
                if (user.getRole() == Role.USER
                                && ticket.getCreatedBy() != null
                                && ticket.getCreatedBy().getId().equals(user.getId())) {

                        return ticket;
                }

                // AGENT can access only tickets assigned to them
                if (user.getRole() == Role.AGENT) {

                        ITAgent agent = itAgentRepository.findByEmail(email)
                                        .orElseThrow(() -> new RuntimeException("IT Agent not found"));

                        if (ticket.getAssignedAgent() != null
                                        && ticket.getAssignedAgent().getId()
                                                        .equals(agent.getId())) {

                                return ticket;
                        }
                }

                throw new AccessDeniedException(
                                "You are not allowed to access this ticket");
        }

        // GET TICKETS VISIBLE TO LOGGED-IN USER
        public List<Ticket> getTicketsVisibleToUser(
                        Authentication authentication) {

                String email = authentication.getName();

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                // ADMIN sees all tickets
                if (user.getRole() == Role.ADMIN) {
                        return ticketRepository.findAll();
                }

                // USER sees tickets created by them
                if (user.getRole() == Role.USER) {
                        return ticketRepository.findByCreatedBy_Id(user.getId());
                }

                // AGENT sees tickets assigned to them
                if (user.getRole() == Role.AGENT) {

                        ITAgent agent = itAgentRepository.findByEmail(email)
                                        .orElseThrow(() -> new RuntimeException("IT Agent not found"));

                        return ticketRepository.findByAssignedAgent_Id(agent.getId());
                }

                throw new AccessDeniedException(
                                "You are not allowed to view tickets");
        }

        // UPDATE TICKET - OWNER OR ADMIN
        public Ticket updateTicket(
                        Long id,
                        Ticket updatedTicket,
                        Authentication authentication) {

                Ticket existingTicket = ticketRepository.findById(id)
                                .orElseThrow(() -> new TicketNotFoundException(
                                                "Ticket not found with ID: " + id));

                User user = userRepository.findByEmail(authentication.getName())
                                .orElseThrow(() -> new RuntimeException("User not found"));

                // ADMIN can update any ticket
                if (user.getRole() != Role.ADMIN) {

                        // Only the USER who created the ticket can update it
                        if (user.getRole() != Role.USER
                                        || existingTicket.getCreatedBy() == null
                                        || !existingTicket.getCreatedBy().getId()
                                                        .equals(user.getId())) {

                                throw new AccessDeniedException(
                                                "You are not allowed to update this ticket");
                        }
                }

                // Update only title and description
                existingTicket.setTitle(updatedTicket.getTitle());
                existingTicket.setDescription(updatedTicket.getDescription());
                existingTicket.setPriority(updatedTicket.getPriority());

                return ticketRepository.save(existingTicket);
        }

        // CHECK WHETHER AGENT IS ASSIGNED TO THIS TICKET
        private void checkAgentAssignment(
                        Long ticketId,
                        Authentication authentication) {

                User user = userRepository.findByEmail(authentication.getName())
                                .orElseThrow(() -> new RuntimeException("User not found"));

                // ADMIN can modify any ticket
                if (user.getRole() == Role.ADMIN) {
                        return;
                }

                // Only AGENT can continue
                if (user.getRole() != Role.AGENT) {
                        throw new AccessDeniedException(
                                        "You are not allowed to modify this ticket");
                }

                ITAgent agent = itAgentRepository.findByEmail(user.getEmail())
                                .orElseThrow(() -> new RuntimeException("IT Agent not found"));

                Ticket ticket = ticketRepository.findById(ticketId)
                                .orElseThrow(() -> new TicketNotFoundException(
                                                "Ticket not found with ID: " + ticketId));

                // Check ticket assignment
                if (ticket.getAssignedAgent() == null
                                || !ticket.getAssignedAgent().getId()
                                                .equals(agent.getId())) {

                        throw new AccessDeniedException(
                                        "You can only modify tickets assigned to you");
                }
        }

        // UPDATE TICKET STATUS - ASSIGNED AGENT OR ADMIN
        public Ticket updateTicketStatus(
                        Long id,
                        TicketStatus status,
                        Authentication authentication) {

                checkAgentAssignment(id, authentication);

                Ticket ticket = ticketRepository.findById(id)
                                .orElseThrow(() -> new TicketNotFoundException(
                                                "Ticket not found with ID: " + id));

                // OPEN -> IN_PROGRESS
                if (ticket.getStatus() == TicketStatus.OPEN
                                && status != TicketStatus.IN_PROGRESS) {

                        throw new IllegalStateException(
                                        "An OPEN ticket can only move to IN_PROGRESS");
                }

                // IN_PROGRESS -> RESOLVED
                if (ticket.getStatus() == TicketStatus.IN_PROGRESS
                                && status != TicketStatus.RESOLVED) {

                        throw new IllegalStateException(
                                        "An IN_PROGRESS ticket can only move to RESOLVED");
                }
                // Resolution notes are required before resolving
                if (ticket.getStatus() == TicketStatus.IN_PROGRESS
                                && status == TicketStatus.RESOLVED
                                && (ticket.getResolutionNotes() == null
                                                || ticket.getResolutionNotes().isBlank())) {

                        throw new IllegalStateException(
                                        "Please add resolution notes before resolving the ticket");
                }

                // RESOLVED cannot be updated
                if (ticket.getStatus() == TicketStatus.RESOLVED) {

                        throw new IllegalStateException(
                                        "A RESOLVED ticket cannot be updated");
                }

                ticket.setStatus(status);

                return ticketRepository.save(ticket);
        }

        // GET MY TICKETS
        public List<Ticket> getMyTickets(Authentication authentication) {

                String email = authentication.getName();

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                return ticketRepository.findByCreatedBy_Id(user.getId());
        }

        // GET TICKETS ASSIGNED TO LOGGED-IN AGENT
        public List<Ticket> getMyAssignedTickets(
                        Authentication authentication) {

                String email = authentication.getName();

                ITAgent agent = itAgentRepository.findByEmail(email)
                                .orElseThrow(() -> new RuntimeException("IT Agent not found"));

                return ticketRepository.findByAssignedAgent_Id(agent.getId());
        }

        // DELETE TICKET
        public void deleteTicket(Long id) {

                Ticket ticket = ticketRepository.findById(id)
                                .orElseThrow(() -> new TicketNotFoundException(
                                                "Ticket not found with ID: " + id));

                ticketRepository.delete(ticket);
        }

        // ASSIGN TICKET TO AGENT
        public Ticket assignTicketToAgent(Long ticketId, Long agentId) {

                Ticket ticket = ticketRepository.findById(ticketId)
                                .orElseThrow(() -> new TicketNotFoundException(
                                                "Ticket not found with ID: " + ticketId));

                ITAgent agent = itAgentRepository.findById(agentId)
                                .orElseThrow(() -> new ITAgentNotFoundException(
                                                "IT Agent not found with ID: " + agentId));

                User user = userRepository.findByEmail(agent.getEmail())
                                .orElseThrow(() -> new AccessDeniedException(
                                                "No matching user account exists"));

                if (user.getRole() != Role.AGENT) {
                        throw new AccessDeniedException(
                                        "Only users with AGENT role can be assigned tickets");
                }

                ticket.setAssignedAgent(agent);

                return ticketRepository.save(ticket);
        }

        // SEARCH TICKETS BY TITLE
        public List<Ticket> searchTicketsByTitle(
                        String title,
                        Authentication authentication) {

                return getTicketsVisibleToUser(authentication)
                                .stream()
                                .filter(ticket -> ticket.getTitle()
                                                .toLowerCase()
                                                .contains(title.toLowerCase()))
                                .toList();
        }

        // FILTER TICKETS BY STATUS
        public List<Ticket> filterTicketsByStatus(
                        TicketStatus status,
                        Authentication authentication) {

                return getTicketsVisibleToUser(authentication)
                                .stream()
                                .filter(ticket -> ticket.getStatus() == status)
                                .toList();
        }

        public Page<Ticket> getAllTickets(
                        Pageable pageable,
                        Authentication authentication,
                        String title,
                        TicketStatus status) {

                List<Ticket> visibleTickets = getTicketsVisibleToUser(authentication);
                // Apply title search
                if (title != null && !title.isBlank()) {
                        visibleTickets = visibleTickets.stream()
                                        .filter(ticket -> ticket.getTitle()
                                                        .toLowerCase()
                                                        .contains(title.toLowerCase()))
                                        .toList();
                }

                // Apply status filter
                if (status != null) {
                        visibleTickets = visibleTickets.stream()
                                        .filter(ticket -> ticket.getStatus() == status)
                                        .toList();
                }

                List<Ticket> sortedTickets = new ArrayList<>(visibleTickets);

                // Apply sorting
                pageable.getSort().forEach(order -> {

                        Comparator<Ticket> comparator;

                        switch (order.getProperty()) {

                                case "id":
                                        comparator = Comparator.comparing(Ticket::getId);
                                        break;

                                case "title":
                                        comparator = Comparator.comparing(
                                                        Ticket::getTitle,
                                                        Comparator.nullsLast(
                                                                        Comparator.naturalOrder()));
                                        break;

                                case "status":
                                        comparator = Comparator.comparing(
                                                        ticket -> ticket.getStatus().name());
                                        break;

                                case "priority":
                                        comparator = Comparator.comparing(
                                                        ticket -> ticket.getPriority().name());
                                        break;

                                case "createdAt":
                                        comparator = Comparator.comparing(
                                                        Ticket::getCreatedAt,
                                                        Comparator.nullsLast(
                                                                        Comparator.naturalOrder()));
                                        break;

                                case "updatedAt":
                                        comparator = Comparator.comparing(
                                                        Ticket::getUpdatedAt,
                                                        Comparator.nullsLast(
                                                                        Comparator.naturalOrder()));
                                        break;

                                default:
                                        throw new IllegalArgumentException(
                                                        "Invalid sort field: " + order.getProperty());
                        }

                        if (order.isDescending()) {
                                comparator = comparator.reversed();
                        }

                        sortedTickets.sort(comparator);
                });

                // Calculate page boundaries
                int start = (int) pageable.getOffset();

                int end = Math.min(
                                start + pageable.getPageSize(),
                                sortedTickets.size());

                List<Ticket> pageContent = start >= sortedTickets.size()
                                ? List.of()
                                : sortedTickets.subList(start, end);

                return new PageImpl<>(
                                pageContent,
                                pageable,
                                sortedTickets.size());
        }

        // ADD RESOLUTION NOTES - ASSIGNED AGENT OR ADMIN
        public Ticket addResolutionNotes(
                        Long ticketId,
                        String resolutionNotes,
                        Authentication authentication) {

                checkAgentAssignment(ticketId, authentication);

                Ticket ticket = ticketRepository.findById(ticketId)
                                .orElseThrow(() -> new TicketNotFoundException(
                                                "Ticket not found with ID: " + ticketId));

                if (ticket.getStatus() != TicketStatus.IN_PROGRESS) {

                        throw new IllegalStateException(
                                        "Resolution notes can only be added to IN_PROGRESS tickets");
                }

                ticket.setResolutionNotes(resolutionNotes);

                return ticketRepository.save(ticket);
        }
}
