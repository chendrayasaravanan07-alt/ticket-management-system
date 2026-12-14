package com.ticketmanagement.service;

import com.ticketmanagement.entity.ITAgent;
import com.ticketmanagement.entity.Ticket;
import com.ticketmanagement.entity.User;
import com.ticketmanagement.enums.Role;
import com.ticketmanagement.enums.TicketPriority;
import com.ticketmanagement.enums.TicketStatus;
import com.ticketmanagement.exception.TicketNotFoundException;
import com.ticketmanagement.repository.ITAgentRepository;
import com.ticketmanagement.repository.TicketRepository;
import com.ticketmanagement.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private ITAgentRepository itAgentRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TicketService ticketService;

    private User user;
    private User agentUser;
    private User admin;
    private ITAgent agent;
    private Ticket ownedTicket;
    private Ticket assignedTicket;

    private Authentication auth(String email) {
        return new UsernamePasswordAuthenticationToken(email, "N/A");
    }

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Test User");
        user.setEmail("user@example.com");
        user.setRole(Role.USER);

        agentUser = new User();
        agentUser.setId(2L);
        agentUser.setName("Test Agent");
        agentUser.setEmail("agent@example.com");
        agentUser.setRole(Role.AGENT);

        admin = new User();
        admin.setId(3L);
        admin.setName("Admin");
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ADMIN);

        agent = new ITAgent();
        agent.setId(2L);
        agent.setName("Test Agent");
        agent.setEmail("agent@example.com");

        ownedTicket = ticket(10L, "My ticket", TicketStatus.OPEN);
        ownedTicket.setCreatedBy(user);

        assignedTicket = ticket(20L, "Assigned ticket", TicketStatus.IN_PROGRESS);
        assignedTicket.setAssignedAgent(agent);
    }

    private Ticket ticket(Long id, String title, TicketStatus status) {
        Ticket ticket = new Ticket();
        ticket.setId(id);
        ticket.setTitle(title);
        ticket.setDescription("Test description");
        ticket.setStatus(status);
        ticket.setPriority(TicketPriority.MEDIUM);
        return ticket;
    }

    @Test
    void createTicket_setsLoggedInUserAsOwner() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.createTicket(new Ticket(), auth(user.getEmail()));

        assertSame(user, result.getCreatedBy());
        verify(ticketRepository).save(result);
    }

    @Test
    void userCanSeeOnlyOwnTickets() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(ticketRepository.findByCreatedBy_Id(1L)).thenReturn(List.of(ownedTicket));

        List<Ticket> result = ticketService.getTicketsVisibleToUser(auth(user.getEmail()));

        assertEquals(List.of(ownedTicket), result);
        verify(ticketRepository).findByCreatedBy_Id(1L);
        verify(ticketRepository, never()).findAll();
    }

    @Test
    void agentCanSeeOnlyAssignedTickets() {
        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));
        when(ticketRepository.findByAssignedAgent_Id(2L)).thenReturn(List.of(assignedTicket));

        List<Ticket> result = ticketService.getTicketsVisibleToUser(auth(agentUser.getEmail()));

        assertEquals(List.of(assignedTicket), result);
    }

    @Test
    void adminCanSeeAllTickets() {
        when(userRepository.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        when(ticketRepository.findAll()).thenReturn(List.of(ownedTicket, assignedTicket));

        List<Ticket> result = ticketService.getTicketsVisibleToUser(auth(admin.getEmail()));

        assertEquals(2, result.size());
    }

    @Test
    void userCanReadOwnTicket() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ownedTicket));
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        assertSame(ownedTicket, ticketService.getTicketById(10L, auth(user.getEmail())));
    }

    @Test
    void userCannotReadAnotherUsersTicket() {
        User other = new User();
        other.setId(99L);
        other.setEmail("other@example.com");
        other.setRole(Role.USER);

        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ownedTicket));
        when(userRepository.findByEmail(other.getEmail())).thenReturn(Optional.of(other));

        assertThrows(AccessDeniedException.class,
                () -> ticketService.getTicketById(10L, auth(other.getEmail())));
    }

    @Test
    void assignedAgentCanReadAssignedTicket() {
        when(ticketRepository.findById(20L)).thenReturn(Optional.of(assignedTicket));
        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));

        assertSame(assignedTicket,
                ticketService.getTicketById(20L, auth(agentUser.getEmail())));
    }

    @Test
    void agentCannotReadUnassignedTicket() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ownedTicket));
        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));

        assertThrows(AccessDeniedException.class,
                () -> ticketService.getTicketById(10L, auth(agentUser.getEmail())));
    }

    @Test
    void ticketOwnerCanUpdateTitleAndDescription() {
        Ticket changes = ticket(0L, "Updated title", TicketStatus.RESOLVED);
        changes.setDescription("Updated description");
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ownedTicket));
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.updateTicket(10L, changes, auth(user.getEmail()));

        assertEquals("Updated title", result.getTitle());
        assertEquals("Updated description", result.getDescription());
        assertEquals(TicketStatus.OPEN, result.getStatus(),
                "User update must not change ticket status");
    }

    @Test
    void userCannotUpdateAnotherUsersTicket() {
        User other = new User();
        other.setId(99L);
        other.setEmail("other@example.com");
        other.setRole(Role.USER);
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ownedTicket));
        when(userRepository.findByEmail(other.getEmail())).thenReturn(Optional.of(other));

        assertThrows(AccessDeniedException.class,
                () -> ticketService.updateTicket(10L, new Ticket(), auth(other.getEmail())));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void assignedAgentCanMoveOpenTicketToInProgress() {
        Ticket openAssigned = ticket(21L, "Open assigned", TicketStatus.OPEN);
        openAssigned.setAssignedAgent(agent);
        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));
        when(ticketRepository.findById(21L)).thenReturn(Optional.of(openAssigned));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.updateTicketStatus(
                21L, TicketStatus.IN_PROGRESS, auth(agentUser.getEmail()));

        assertEquals(TicketStatus.IN_PROGRESS, result.getStatus());
    }

    @Test
    void agentCannotChangeStatusOfTicketAssignedToSomeoneElse() {
        ITAgent anotherAgent = new ITAgent();
        anotherAgent.setId(88L);
        anotherAgent.setEmail("another@example.com");
        Ticket ticketAssignedElsewhere = ticket(22L, "Other agent ticket", TicketStatus.OPEN);
        ticketAssignedElsewhere.setAssignedAgent(anotherAgent);

        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));
        when(ticketRepository.findById(22L)).thenReturn(Optional.of(ticketAssignedElsewhere));

        assertThrows(AccessDeniedException.class,
                () -> ticketService.updateTicketStatus(
                        22L, TicketStatus.IN_PROGRESS, auth(agentUser.getEmail())));
    }

    @Test
    void openTicketCannotJumpDirectlyToResolved() {
        Ticket openAssigned = ticket(21L, "Open assigned", TicketStatus.OPEN);
        openAssigned.setAssignedAgent(agent);
        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));
        when(ticketRepository.findById(21L)).thenReturn(Optional.of(openAssigned));

        assertThrows(IllegalStateException.class,
                () -> ticketService.updateTicketStatus(
                        21L, TicketStatus.RESOLVED, auth(agentUser.getEmail())));
    }

    @Test
    void assignedAgentCanAddResolutionNotesToInProgressTicket() {
        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));
        when(ticketRepository.findById(20L)).thenReturn(Optional.of(assignedTicket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.addResolutionNotes(
                20L, "Fixed and verified", auth(agentUser.getEmail()));

        assertEquals("Fixed and verified", result.getResolutionNotes());
    }

    @Test
    void cannotAddResolutionNotesToOpenTicket() {
        Ticket openAssigned = ticket(21L, "Open assigned", TicketStatus.OPEN);
        openAssigned.setAssignedAgent(agent);
        when(userRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agentUser));
        when(itAgentRepository.findByEmail(agentUser.getEmail())).thenReturn(Optional.of(agent));
        when(ticketRepository.findById(21L)).thenReturn(Optional.of(openAssigned));

        assertThrows(IllegalStateException.class,
                () -> ticketService.addResolutionNotes(
                        21L, "Not allowed yet", auth(agentUser.getEmail())));
    }

    @Test
    void nonexistentTicketReturnsNotFound() {
        when(ticketRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(TicketNotFoundException.class,
                () -> ticketService.getTicketById(999L, auth(user.getEmail())));
    }

    @Test
    void paginationReturnsRequestedPage() {
        when(userRepository.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        when(ticketRepository.findAll()).thenReturn(List.of(
                ticket(1L, "A", TicketStatus.OPEN),
                ticket(2L, "B", TicketStatus.OPEN),
                ticket(3L, "C", TicketStatus.OPEN)));

        Page<Ticket> result = ticketService.getAllTickets(
                PageRequest.of(0, 2, Sort.by("id").ascending()),
                auth(admin.getEmail()),
                null,
                null);

        assertEquals(2, result.getContent().size());
        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
    }
}
