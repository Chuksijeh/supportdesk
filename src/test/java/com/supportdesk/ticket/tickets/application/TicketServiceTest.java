package com.supportdesk.ticket.tickets.application;

import com.supportdesk.ticket.tickets.domain.Ticket;
import com.supportdesk.ticket.tickets.domain.TicketPriority;
import com.supportdesk.ticket.tickets.domain.TicketRepository;
import com.supportdesk.ticket.tickets.domain.TicketStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");

    @Mock
    TicketRepository repository;

    TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void openSavesAnOpenTicketStampedWithClockTime() {
        when(repository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        var ticket = service.open(new OpenTicketCommand("Printer is on fire", null, TicketPriority.HIGH));

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getCreatedAt()).isEqualTo(NOW);
        verify(repository).save(ticket);
    }

    @Test
    void getByIdThrowsWhenTicketDoesNotExist() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(42L))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void changeStatusMovesTheTicket() {
        var existing = Ticket.open("Printer", null, TicketPriority.LOW, NOW);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        var result = service.changeStatus(1L, TicketStatus.IN_PROGRESS);

        assertThat(result.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }
}