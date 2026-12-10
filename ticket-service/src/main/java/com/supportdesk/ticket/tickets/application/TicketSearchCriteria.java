package com.supportdesk.ticket.tickets.application;

import com.supportdesk.ticket.tickets.domain.TicketPriority;
import com.supportdesk.ticket.tickets.domain.TicketStatus;

import java.util.UUID;

public record TicketSearchCriteria(TicketStatus status, TicketPriority priority, UUID reporterId) {}