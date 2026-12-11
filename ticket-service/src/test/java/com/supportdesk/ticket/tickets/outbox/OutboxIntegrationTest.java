package com.supportdesk.ticket.outbox;

import com.jayway.jsonpath.JsonPath;
import com.supportdesk.ticket.tickets.application.DomainEventPublisher;
import com.supportdesk.ticket.tickets.application.OpenTicketCommand;
import com.supportdesk.ticket.tickets.application.Requester;
import com.supportdesk.ticket.tickets.application.TicketService;
import com.supportdesk.ticket.tickets.domain.TicketEvent;
import com.supportdesk.ticket.tickets.domain.TicketPriority;
import com.supportdesk.ticket.tickets.domain.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.UUID;

import static com.supportdesk.ticket.testsupport.TestTokens.agent;
import static com.supportdesk.ticket.testsupport.TestTokens.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class OutboxIntegrationTest {

    private static final UUID ALICE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID AGENT = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired TicketRepository tickets;
    @Autowired OutboxEventRepository outbox;
    @Autowired TicketService service;
    @Autowired DomainEventPublisher publisher;
    @Autowired TransactionTemplate tx;

    @BeforeEach
    void clean() {
        outbox.deleteAll();
        tickets.deleteAll();
    }

    @Test
    void openingATicketRecordsAnOutboxEvent() throws Exception {
        var response = mvc.perform(post("/tickets").with(customer(ALICE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Printer is on fire","priority":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number ticketId = JsonPath.read(response, "$.id");

        var recorded = outbox.findAll();
        assertThat(recorded).hasSize(1);
        var event = recorded.get(0);
        assertThat(event.getEventType()).isEqualTo("ticket.opened");
        assertThat(event.getAggregateId()).isEqualTo(String.valueOf(ticketId.longValue()));
        assertThat(event.getPublishedAt()).isNull();   // the relay (Bit 12) has not run yet

        String reporter = JsonPath.read(event.getPayload(), "$.reporterId");
        String title = JsonPath.read(event.getPayload(), "$.title");
        assertThat(reporter).isEqualTo(ALICE.toString());
        assertThat(title).isEqualTo("Printer is on fire");
    }

    @Test
    void onlySuccessfulStatusChangesRecordEvents() throws Exception {
        var response = mvc.perform(post("/tickets").with(customer(ALICE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Needs work","priority":"LOW"}
                                """))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");

        mvc.perform(patch("/tickets/" + id + "/status").with(agent(AGENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PROGRESS"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(patch("/tickets/" + id + "/status").with(agent(AGENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"CLOSED"}
                                """))
                .andExpect(status().isConflict());   // IN_PROGRESS -> CLOSED is not allowed

        assertThat(outbox.findAll())
                .extracting(OutboxEvent::getEventType)
                .containsExactlyInAnyOrder("ticket.opened", "ticket.status-changed");
    }

    @Test
    void theEventRollsBackTogetherWithTheTicket() {
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            service.open(new OpenTicketCommand("Doomed", null, TicketPriority.LOW), new Requester(ALICE, false));
            throw new IllegalStateException("something fails after the business logic");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(tickets.count()).isZero();
        assertThat(outbox.count()).isZero();   // no ghost event for a ticket that never existed
    }

    @Test
    void eventsCannotBePublishedOutsideATransaction() {
        var event = new TicketEvent.Opened(UUID.randomUUID(), Instant.now(), 1L, ALICE, "t", TicketPriority.LOW);

        assertThatThrownBy(() -> publisher.publish(event))
                .isInstanceOf(IllegalTransactionStateException.class);
    }
}