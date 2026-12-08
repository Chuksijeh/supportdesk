package com.supportdesk.ticket.tickets.application;

import com.supportdesk.ticket.tickets.domain.TicketPriority;

public record OpenTicketCommand(String title, String description, TicketPriority priority) {}