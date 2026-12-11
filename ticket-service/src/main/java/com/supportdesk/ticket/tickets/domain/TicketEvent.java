package com.supportdesk.ticket.tickets.domain;

import java.time.Instant;
import java.util.UUID;

public sealed interface TicketEvent {

    UUID eventId();

    Instant occurredAt();

    Long ticketId();

    /** Stable name on the wire. Consumers depend on it, so never rename it casually. */
    default String type() {
        return switch (this) {
            case Opened opened -> "ticket.opened";
            case StatusChanged changed -> "ticket.status-changed";
        };
    }

    record Opened(UUID eventId, Instant occurredAt, Long ticketId,
                  UUID reporterId, String title, TicketPriority priority) implements TicketEvent {}

    record StatusChanged(UUID eventId, Instant occurredAt, Long ticketId,
                         UUID reporterId, TicketStatus from, TicketStatus to,
                         UUID changedBy) implements TicketEvent {}
}