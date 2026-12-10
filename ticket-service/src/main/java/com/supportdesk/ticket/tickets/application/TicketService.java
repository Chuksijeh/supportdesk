package com.supportdesk.ticket.tickets.application;

import com.supportdesk.ticket.tickets.domain.Ticket;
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
    private final Clock clock;

    public TicketService(TicketRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public Ticket open(OpenTicketCommand command, Requester requester) {
        var ticket = Ticket.open(command.title(), command.description(), command.priority(),
                requester.id(), clock.instant());
        return repository.save(ticket);
    }

    @Transactional(readOnly = true)
    public Ticket getById(Long id, Requester requester) {
        return repository.findById(id)
                .filter(ticket -> requester.staff() || ticket.isReportedBy(requester.id()))
                .orElseThrow(() -> new TicketNotFoundException(id));   // same answer for "missing" and "not yours"
    }

    @Transactional(readOnly = true)
    public Page<Ticket> search(TicketSearchCriteria criteria, Pageable pageable, Requester requester) {
        // customers are forced to their own tickets; staff may optionally filter by reporter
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
        ticket.changeStatus(next);
        return ticket;
    }

    @Transactional(readOnly = true)
    public Page<Ticket> search(TicketSearchCriteria criteria, Pageable pageable) {
        // id as final tie-breaker makes paging deterministic
        var stable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                pageable.getSort().and(Sort.by(Sort.Direction.DESC, "id")));
        return repository.findAll(
                TicketSpecifications.withFilters(criteria.status(), criteria.priority(), null), stable);
    }
}