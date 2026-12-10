package com.supportdesk.ticket.tickets.domain;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class TicketRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    TicketRepository repository;

    private final Instant now = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void savesAndLoadsATicket() {
        var saved = repository.saveAndFlush(
                Ticket.open("Printer is on fire", "Smoke visible", TicketPriority.HIGH, UUID.randomUUID(), now));

        assertThat(saved.getId()).isNotNull();
        var loaded = repository.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getTitle()).isEqualTo("Printer is on fire");
        assertThat(loaded.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(loaded.getCreatedAt()).isEqualTo(now);
    }

    @Test
    void findsTicketsByStatus() {
        repository.saveAndFlush(Ticket.open("First", null, TicketPriority.LOW, UUID.randomUUID(), now));

        assertThat(repository.findByStatus(TicketStatus.OPEN)).hasSize(1);
        assertThat(repository.findByStatus(TicketStatus.CLOSED)).isEmpty();
    }

    @Test
    void specificationFiltersByStatusAndPriority() {
        repository.save(Ticket.open("A", null, TicketPriority.HIGH, UUID.randomUUID(), now));
        var b = repository.save(Ticket.open("B", null, TicketPriority.LOW, UUID.randomUUID(), now));
        b.changeStatus(TicketStatus.IN_PROGRESS);
        repository.flush();

        var open = repository.findAll(
                TicketSpecifications.withFilters(TicketStatus.OPEN, null, null), PageRequest.of(0, 10));
        var low = repository.findAll(
                TicketSpecifications.withFilters(null, TicketPriority.LOW, null), PageRequest.of(0, 10));

        assertThat(open.getContent()).extracting(Ticket::getTitle).containsExactly("A");
        assertThat(low.getContent()).extracting(Ticket::getTitle).containsExactly("B");
    }
}