package com.supportdesk.ticket.tickets.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TicketEventTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void wireNamesAreStable() {
        var opened = new TicketEvent.Opened(UUID.randomUUID(), NOW, 1L, UUID.randomUUID(), "t", TicketPriority.LOW);
        var changed = new TicketEvent.StatusChanged(UUID.randomUUID(), NOW, 1L, UUID.randomUUID(),
                TicketStatus.OPEN, TicketStatus.CLOSED, UUID.randomUUID());

        assertThat(opened.type()).isEqualTo("ticket.opened");
        assertThat(changed.type()).isEqualTo("ticket.status-changed");
    }
}