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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");
    private static final UUID ALICE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BOB = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Requester ALICE_CUSTOMER = new Requester(ALICE, false);
    private static final Requester BOB_CUSTOMER = new Requester(BOB, false);
    private static final Requester AGENT = new Requester(UUID.fromString("33333333-3333-3333-3333-333333333333"), true);

    @Mock
    TicketRepository repository;

    TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void openRecordsTheRequesterAsReporter() {
        when(repository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        var ticket = service.open(
                new OpenTicketCommand("Printer is on fire", null, TicketPriority.HIGH), ALICE_CUSTOMER);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getReporterId()).isEqualTo(ALICE);
        assertThat(ticket.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void customerCanReadTheirOwnTicket() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticketOf(ALICE)));

        assertThat(service.getById(1L, ALICE_CUSTOMER).getReporterId()).isEqualTo(ALICE);
    }

    @Test
    void customerCannotReadSomeoneElsesTicketAndGetsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticketOf(ALICE)));

        assertThatThrownBy(() -> service.getById(1L, BOB_CUSTOMER))
                .isInstanceOf(TicketNotFoundException.class);
    }

    @Test
    void agentCanReadAnyTicket() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticketOf(ALICE)));

        assertThat(service.getById(1L, AGENT)).isNotNull();
    }

    @Test
    void getByIdThrowsWhenTicketDoesNotExist() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(42L, AGENT))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void agentChangesStatus() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticketOf(ALICE)));

        var result = service.changeStatus(1L, TicketStatus.IN_PROGRESS, AGENT);

        assertThat(result.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void customerCannotChangeStatusEvenOnTheirOwnTicket() {
        assertThatThrownBy(() -> service.changeStatus(1L, TicketStatus.CLOSED, ALICE_CUSTOMER))
                .isInstanceOf(OperationNotAllowedException.class);
        verifyNoInteractions(repository);
    }

    private static Ticket ticketOf(UUID reporter) {
        return Ticket.open("Printer", null, TicketPriority.LOW, reporter, NOW);
    }
}