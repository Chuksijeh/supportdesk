package com.supportdesk.ticket.tickets.web;

import com.supportdesk.ticket.tickets.application.OpenTicketCommand;
import com.supportdesk.ticket.tickets.application.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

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
}