package com.supportdesk.ticket.tickets;

import com.jayway.jsonpath.JsonPath;
import com.supportdesk.ticket.tickets.domain.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static com.supportdesk.ticket.testsupport.TestTokens.agent;
import static com.supportdesk.ticket.testsupport.TestTokens.customer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TicketApiIntegrationTest {

    private static final UUID ALICE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BOB = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID AGENT = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired
    MockMvc mvc;

    @Autowired
    TicketRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void staffFiltersAndPaginatesAllTickets() throws Exception {
        create("one", "LOW", ALICE);
        create("two", "LOW", BOB);
        create("urgent one", "URGENT", ALICE);

        mvc.perform(get("/tickets").param("priority", "URGENT").with(agent(AGENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("urgent one"));

        mvc.perform(get("/tickets").param("size", "2").with(agent(AGENT)))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void rejectsUnsupportedSortAndInvalidFilter() throws Exception {
        mvc.perform(get("/tickets").param("sort", "description,asc").with(agent(AGENT)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid sort"));

        mvc.perform(get("/tickets").param("status", "BANANA").with(agent(AGENT)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customerSeesOnlyTheirOwnTicketsEvenWhenAskingForOthers() throws Exception {
        create("alice 1", "LOW", ALICE);
        create("alice 2", "LOW", ALICE);
        create("bob 1", "LOW", BOB);

        mvc.perform(get("/tickets").with(customer(ALICE)))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/tickets").with(customer(BOB)))
                .andExpect(jsonPath("$.totalElements").value(1));

        // Alice tries to list Bob's tickets through the reporterId filter: ignored for customers
        mvc.perform(get("/tickets").param("reporterId", BOB.toString()).with(customer(ALICE)))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].reporterId").value(ALICE.toString()));
    }

    @Test
    void customerCannotReadSomeoneElsesTicket() throws Exception {
        long id = create("alice secret", "LOW", ALICE);

        mvc.perform(get("/tickets/" + id).with(customer(ALICE))).andExpect(status().isOk());
        mvc.perform(get("/tickets/" + id).with(customer(BOB))).andExpect(status().isNotFound());
        mvc.perform(get("/tickets/" + id).with(agent(AGENT))).andExpect(status().isOk());
    }

    @Test
    void onlyAgentsCanChangeStatus() throws Exception {
        long id = create("needs work", "LOW", ALICE);
        var body = """
                {"status":"IN_PROGRESS"}
                """;

        mvc.perform(patch("/tickets/" + id + "/status").with(customer(ALICE))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/tickets/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/tickets/" + id + "/status").with(agent(AGENT))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void reporterComesFromTheTokenNeverFromTheBody() throws Exception {
        mvc.perform(post("/tickets").with(customer(ALICE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"spoof","priority":"LOW","reporterId":"%s"}
                                """.formatted(BOB)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reporterId").value(ALICE.toString()));
    }

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mvc.perform(get("/tickets")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    private long create(String title, String priority, UUID reporter) throws Exception {
        var body = mvc.perform(post("/tickets").with(customer(reporter))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","priority":"%s"}
                                """.formatted(title, priority)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}