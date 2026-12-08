package com.supportdesk.ticket.tickets.domain;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(TicketStatus from, TicketStatus to) {
        super("Cannot move ticket from " + from + " to " + to);
    }
}