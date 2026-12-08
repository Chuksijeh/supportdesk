package com.supportdesk.ticket.tickets.web;

import com.supportdesk.ticket.tickets.domain.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(@NotNull TicketStatus status) {}