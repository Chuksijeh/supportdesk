package com.supportdesk.ticket.tickets.web;

import com.supportdesk.ticket.config.SecurityConfig;
import com.supportdesk.ticket.tickets.application.OpenTicketCommand;
import com.supportdesk.ticket.tickets.application.Requester;
import com.supportdesk.ticket.tickets.application.TicketNotFoundException;
import com.supportdesk.ticket.tickets.application.TicketService;
import com.supportdesk.ticket.tickets.domain.InvalidStatusTransitionException;
import com.supportdesk.ticket.tickets.domain.Ticket;
import com.supportdesk.ticket.tickets.domain.TicketPriority;
import com.supportdesk.ticket.tickets.domain.TicketStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static com.supportdesk.ticket.testsupport.TestTokens.agent;
import static com.supportdesk.ticket.testsupport.TestTokens.customer;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TicketController.class)
@Import(SecurityConfig.class)
class TicketControllerTest {

    private static final UUID ALICE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID AGENT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TicketService service;

    @MockitoBean
    JwtDecoder jwtDecoder;   // satisfies the resource-server config; tokens are simulated with jwt()

    @Test
    void createUsesTheTokenSubjectAsReporterAndReturns201() throws Exception {
        var ticket = Ticket.open("Printer is on fire", null, TicketPriority.HIGH, ALICE,
                Instant.parse("2026-12-08T10:00:00Z"));
        ReflectionTestUtils.setField(ticket, "id", 1L);
        when(service.open(any(OpenTicketCommand.class), eq(new Requester(ALICE, false)))).thenReturn(ticket);

        mvc.perform(post("/tickets")
                        .with(customer(ALICE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Printer is on fire","priority":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/tickets/1"))
                .andExpect(jsonPath("$.reporterId").value(ALICE.toString()))
                .andExpect(jsonPath("$.status").value("OPEN"));

        verify(service).open(any(OpenTicketCommand.class), eq(new Requester(ALICE, false)));
    }

    @Test
    void requestsWithoutATokenGet401() throws Exception {
        mvc.perform(get("/tickets/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/tickets")).andExpect(status().isUnauthorized());
    }

    @Test
    void createWithBlankTitleReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/tickets")
                        .with(customer(ALICE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","priority":"HIGH"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void unknownOrForeignTicketReturns404ProblemDetail() throws Exception {
        when(service.getById(eq(99L), any(Requester.class))).thenThrow(new TicketNotFoundException(99L));

        mvc.perform(get("/tickets/99").with(customer(ALICE)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ticket not found"));
    }

    @Test
    void customersCannotChangeStatus() throws Exception {
        mvc.perform(patch("/tickets/1/status")
                        .with(customer(ALICE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PROGRESS"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void agentsGet409ForIllegalTransitions() throws Exception {
        when(service.changeStatus(eq(1L), eq(TicketStatus.RESOLVED), eq(new Requester(AGENT_ID, true))))
                .thenThrow(new InvalidStatusTransitionException(TicketStatus.OPEN, TicketStatus.RESOLVED));

        mvc.perform(patch("/tickets/1/status")
                        .with(agent(AGENT_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"RESOLVED"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Invalid status transition"));
    }
}