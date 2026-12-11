package com.supportdesk.ticket.tickets.application;

import com.supportdesk.ticket.tickets.domain.Ticket;
import com.supportdesk.ticket.tickets.domain.TicketEvent;
import com.supportdesk.ticket.tickets.domain.TicketRepository;
import com.supportdesk.ticket.tickets.domain.TicketSpecifications;
import com.supportdesk.ticket.tickets.domain.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class TicketService {

    private final TicketRepository repository;
    private final DomainEventPublisher events;
    private final Clock clock;

    public TicketService(TicketRepository repository, DomainEventPublisher events, Clock clock) {
        this.repository = repository;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Ticket open(OpenTicketCommand command, Requester requester) {
        var ticket = repository.save(Ticket.open(
                command.title(), command.description(), command.priority(),
                requester.id(), clock.instant()));

        events.publish(new TicketEvent.Opened(
                UUID.randomUUID(), clock.instant(), ticket.getId(),
                ticket.getReporterId(), ticket.getTitle(), ticket.getPriority()));
        return ticket;
    }

    @Transactional(readOnly = true)
    public Ticket getById(Long id, Requester requester) {
        return repository.findById(id)
                .filter(ticket -> requester.staff() || ticket.isReportedBy(requester.id()))
                .orElseThrow(() -> new TicketNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<Ticket> search(TicketSearchCriteria criteria, Pageable pageable, Requester requester) {
        UUID reporter = requester.staff() ? criteria.reporterId() : requester.id();
        var stable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                pageable.getSort().and(Sort.by(Sort.Direction.DESC, "id")));
        return repository.findAll(
                TicketSpecifications.withFilters(criteria.status(), criteria.priority(), reporter), stable);
    }

    @Transactional
    public Ticket changeStatus(Long id, TicketStatus next, Requester requester) {
        if (!requester.staff()) {
            throw new OperationNotAllowedException("Only support staff can change a ticket's status");
        }
        var ticket = repository.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
        var from = ticket.getStatus();

        ticket.changeStatus(next);   // throws if the transition is illegal: no event is published then

        events.publish(new TicketEvent.StatusChanged(
                UUID.randomUUID(), clock.instant(), ticket.getId(),
                ticket.getReporterId(), from, next, requester.id()));
        return ticket;
    }
}