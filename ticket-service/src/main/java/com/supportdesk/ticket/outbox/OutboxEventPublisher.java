package com.supportdesk.ticket.outbox;

import com.supportdesk.ticket.tickets.application.DomainEventPublisher;
import com.supportdesk.ticket.tickets.domain.TicketEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Component
class OutboxEventPublisher implements DomainEventPublisher {

    private final OutboxEventRepository repository;
    private final JsonMapper jsonMapper;

    OutboxEventPublisher(OutboxEventRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    /**
     * MANDATORY: this must run inside the caller's business transaction. Called without one
     * it fails fast, so an event can never be recorded separately from the change it describes.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(TicketEvent event) {
        // if serialization fails, the exception propagates and the whole business change rolls back
        var payload = jsonMapper.writeValueAsString(event);
        repository.save(OutboxEvent.pending(
                event.eventId(), "Ticket", String.valueOf(event.ticketId()),
                event.type(), payload, event.occurredAt()));
    }
}