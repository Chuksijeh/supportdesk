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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/tickets")
class TicketController {

    private static final Set<String> SORTABLE = Set.of("createdAt", "priority", "status", "id");

    private final TicketService tickets;

    TicketController(TicketService tickets) {
        this.tickets = tickets;
    }

    @PostMapping
    ResponseEntity<TicketResponse> create(
            @Valid @RequestBody CreateTicketRequest request,
            @AuthenticationPrincipal Jwt jwt,
            UriComponentsBuilder uri) {
        var ticket = tickets.open(
                new OpenTicketCommand(request.title(), request.description(), request.priority()),
                Requesters.from(jwt));
        URI location = uri.path("/tickets/{id}").build(ticket.getId());
        return ResponseEntity.created(location).body(TicketResponse.from(ticket));
    }

    @GetMapping("/{id}")
    TicketResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return TicketResponse.from(tickets.getById(id, Requesters.from(jwt)));
    }

    @GetMapping
    PageResponse<TicketResponse> list(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) UUID reporterId,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        pageable.getSort().forEach(order -> {
            if (!SORTABLE.contains(order.getProperty())) {
                throw new InvalidSortException(order.getProperty());
            }
        });
        var page = tickets.search(
                new TicketSearchCriteria(status, priority, reporterId), pageable, Requesters.from(jwt));
        return PageResponse.from(page, TicketResponse::from);
    }

    @PatchMapping("/{id}/status")
    TicketResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody ChangeStatusRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return TicketResponse.from(tickets.changeStatus(id, request.status(), Requesters.from(jwt)));
    }
}