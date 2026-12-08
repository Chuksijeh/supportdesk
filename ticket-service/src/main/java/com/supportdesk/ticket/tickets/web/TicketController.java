package com.supportdesk.ticket.tickets.web;

import com.supportdesk.ticket.tickets.application.OpenTicketCommand;
import com.supportdesk.ticket.tickets.application.TicketSearchCriteria;
import com.supportdesk.ticket.tickets.application.TicketService;
import com.supportdesk.ticket.tickets.domain.TicketPriority;
import com.supportdesk.ticket.tickets.domain.TicketStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping("/tickets")
class TicketController {

    private final TicketService tickets;

    TicketController(TicketService tickets) {
        this.tickets = tickets;
    }

    @PostMapping
    ResponseEntity<TicketResponse> create(
            @Valid @RequestBody CreateTicketRequest request, UriComponentsBuilder uri) {
        var ticket = tickets.open(
                new OpenTicketCommand(request.title(), request.description(), request.priority()));
        URI location = uri.path("/tickets/{id}").build(ticket.getId());
        return ResponseEntity.created(location).body(TicketResponse.from(ticket));
    }

    @GetMapping("/{id}")
    TicketResponse get(@PathVariable Long id) {
        return TicketResponse.from(tickets.getById(id));
    }

    @PatchMapping("/{id}/status")
    TicketResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return TicketResponse.from(tickets.changeStatus(id, request.status()));
    }

    private static final Set<String> SORTABLE = Set.of("createdAt", "priority", "status", "id");

    @GetMapping
    PageResponse<TicketResponse> list(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        pageable.getSort().forEach(order -> {
            if (!SORTABLE.contains(order.getProperty())) {
                throw new InvalidSortException(order.getProperty());
            }
        });
        var page = tickets.search(new TicketSearchCriteria(status, priority), pageable);
        return PageResponse.from(page, TicketResponse::from);
    }
}