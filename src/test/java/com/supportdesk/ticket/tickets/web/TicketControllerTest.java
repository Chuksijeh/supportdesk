package com.supportdesk.ticket.tickets.web;

import com.supportdesk.ticket.tickets.application.OpenTicketCommand;
import com.supportdesk.ticket.tickets.application.TicketNotFoundException;
import com.supportdesk.ticket.tickets.application.TicketService;
import com.supportdesk.ticket.tickets.domain.InvalidStatusTransitionException;
import com.supportdesk.ticket.tickets.domain.Ticket;
import com.supportdesk.ticket.tickets.domain.TicketPriority;
import com.supportdesk.ticket.tickets.domain.TicketStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TicketController.class)
class TicketControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TicketService service;

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        var ticket = Ticket.open("Printer is on fire", null, TicketPriority.HIGH,
                Instant.parse("2026-12-08T10:00:00Z"));
        ReflectionTestUtils.setField(ticket, "id", 1L);
        when(service.open(any(OpenTicketCommand.class))).thenReturn(ticket);

        mvc.perform(post("/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Printer is on fire","priority":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/tickets/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void createWithBlankTitleReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","priority":"HIGH"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void unknownTicketReturns404ProblemDetail() throws Exception {
        when(service.getById(99L)).thenThrow(new TicketNotFoundException(99L));

        mvc.perform(get("/tickets/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ticket not found"));
    }

    @Test
    void illegalTransitionReturns409() throws Exception {
        when(service.changeStatus(eq(1L), eq(TicketStatus.RESOLVED)))
                .thenThrow(new InvalidStatusTransitionException(TicketStatus.OPEN, TicketStatus.RESOLVED));

        mvc.perform(patch("/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"RESOLVED"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Invalid status transition"));
    }
}