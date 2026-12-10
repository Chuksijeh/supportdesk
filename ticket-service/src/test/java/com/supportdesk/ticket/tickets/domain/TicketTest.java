package com.supportdesk.ticket.tickets.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void newTicketStartsOpenWithTrimmedTitle() {
        var ticket = Ticket.open("  Printer is on fire  ", "Smoke visible", TicketPriority.HIGH, UUID.randomUUID(), NOW);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getTitle()).isEqualTo("Printer is on fire");
        assertThat(ticket.getPriority()).isEqualTo(TicketPriority.HIGH);
        assertThat(ticket.getCreatedAt()).isEqualTo(NOW);
        assertThat(ticket.getId()).isNull(); // assigned by the database on save
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n"})
    void blankTitleIsRejected(String title) {
        assertThatThrownBy(() -> Ticket.open(title, null, TicketPriority.LOW, UUID.randomUUID(), NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("title");
    }

    @Test
    void missingPriorityIsRejected() {
        assertThatThrownBy(() -> Ticket.open("Title", null, null, UUID.randomUUID(), NOW))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void newTicketRecordsItsReporter() {
        var reporter = java.util.UUID.randomUUID();

        var ticket = Ticket.open("Title", null, TicketPriority.LOW, reporter, NOW);

        assertThat(ticket.isReportedBy(reporter)).isTrue();
        assertThat(ticket.isReportedBy(java.util.UUID.randomUUID())).isFalse();
    }

    @Test
    void missingReporterIsRejected() {
        assertThatThrownBy(() -> Ticket.open("Title", null, TicketPriority.LOW, null, NOW))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "OPEN,IN_PROGRESS", "OPEN,CLOSED",
            "IN_PROGRESS,RESOLVED", "IN_PROGRESS,OPEN",
            "RESOLVED,CLOSED", "RESOLVED,IN_PROGRESS"
    })
    void allowedTransitionsChangeTheStatus(TicketStatus from, TicketStatus to) {
        var ticket = ticketIn(from);

        ticket.changeStatus(to);

        assertThat(ticket.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest
    @CsvSource({
            "OPEN,RESOLVED", "OPEN,OPEN",
            "IN_PROGRESS,CLOSED", "RESOLVED,OPEN",
            "CLOSED,OPEN", "CLOSED,IN_PROGRESS", "CLOSED,RESOLVED", "CLOSED,CLOSED"
    })
    void forbiddenTransitionsAreRejectedAndLeaveTheStatusUnchanged(TicketStatus from, TicketStatus to) {
        var ticket = ticketIn(from);

        assertThatThrownBy(() -> ticket.changeStatus(to))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(from);
    }

    private static Ticket ticketIn(TicketStatus status) {
        var ticket = Ticket.open("Title", null, TicketPriority.MEDIUM, UUID.randomUUID(), NOW);
        ReflectionTestUtils.setField(ticket, "status", status);
        return ticket;
    }
}