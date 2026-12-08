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

@Service
public class TicketService {

    private final TicketRepository repository;
    private final Clock clock;

    public TicketService(TicketRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public Ticket open(OpenTicketCommand command) {
        var ticket = Ticket.open(
                command.title(), command.description(), command.priority(), clock.instant());
        return repository.save(ticket);
    }

    @Transactional(readOnly = true)
    public Ticket getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
    }

    @Transactional
    public Ticket changeStatus(Long id, TicketStatus next) {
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
                TicketSpecifications.withFilters(criteria.status(), criteria.priority()), stable);
    }
}