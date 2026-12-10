package com.supportdesk.ticket.tickets.web;

import com.supportdesk.ticket.tickets.domain.Ticket;
import com.supportdesk.ticket.tickets.domain.TicketPriority;
import com.supportdesk.ticket.tickets.domain.TicketStatus;

import java.time.Instant;
import java.util.UUID;

public record TicketResponse(
        Long id,
        String title,
        String description,
        TicketStatus status,
        TicketPriority priority,
        UUID reporterId,
        Instant createdAt
) {
    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getReporterId(),
                ticket.getCreatedAt());
    }
}