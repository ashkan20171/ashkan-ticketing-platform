package com.ashkan.ticketing.ticket.service;

import com.ashkan.ticketing.ticket.domain.*;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketServiceAccessTest {
    @Test
    void customerCannotReadAnotherCustomersTicket() {
        TicketRepository tickets = mock(TicketRepository.class);
        UserRepository users = mock(UserRepository.class);
        User customer = new User("Customer", "customer@example.com", "hash", Role.CUSTOMER);
        User other = new User("Other", "other@example.com", "hash", Role.CUSTOMER);
        Ticket ticket = new Ticket("Cannot sign in", "Login page fails", TicketCategory.TECHNICAL,
                TicketPriority.MEDIUM, other, null);
        when(users.findByEmailIgnoreCase("customer@example.com")).thenReturn(Optional.of(customer));
        when(tickets.findDetailedById(ticket.getId())).thenReturn(Optional.of(ticket));
        TicketService service = new TicketService(tickets, users);
        var auth = new UsernamePasswordAuthenticationToken("customer@example.com", "", java.util.List.of());
        assertThrows(ResponseStatusException.class, () -> service.get(ticket.getId(), auth));
    }
}
