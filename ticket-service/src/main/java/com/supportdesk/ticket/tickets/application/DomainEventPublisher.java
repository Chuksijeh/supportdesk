package com.supportdesk.ticket.tickets.application;

import com.supportdesk.ticket.tickets.domain.TicketEvent;

/** Port: publish a domain event as part of the caller's transaction. */
public interface DomainEventPublisher {

    void publish(TicketEvent event);
}