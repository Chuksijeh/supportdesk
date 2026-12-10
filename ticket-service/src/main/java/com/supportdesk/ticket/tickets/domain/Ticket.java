package com.supportdesk.ticket.tickets.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketPriority priority;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private long version;

    @Column(name = "reporter_id", nullable = false, updatable = false)
    private UUID reporterId;

    protected Ticket() {
        // required by JPA
    }

    private Ticket(String title, String description, TicketPriority priority,
                   UUID reporterId, Instant createdAt) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.reporterId = reporterId;
        this.status = TicketStatus.OPEN;
        this.createdAt = createdAt;
    }

    /** The only way to create a ticket: a new ticket is always OPEN. */
    public static Ticket open(String title, String description, TicketPriority priority,
                              UUID reporterId, Instant now) {
        Objects.requireNonNull(priority, "priority must not be null");
        Objects.requireNonNull(reporterId, "reporterId must not be null");
        Objects.requireNonNull(now, "now must not be null");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        return new Ticket(title.strip(), description, priority, reporterId, now);
    }

    public boolean isReportedBy(UUID userId) {
        return reporterId.equals(userId);
    }

    public UUID getReporterId() { return reporterId; }

    public void changeStatus(TicketStatus next) {
        if (!canMoveTo(next)) {
            throw new InvalidStatusTransitionException(status, next);
        }
        this.status = next;
    }

    public boolean canMoveTo(TicketStatus next) {
        return switch (status) {
            case OPEN        -> next == TicketStatus.IN_PROGRESS || next == TicketStatus.CLOSED;
            case IN_PROGRESS -> next == TicketStatus.RESOLVED || next == TicketStatus.OPEN;
            case RESOLVED    -> next == TicketStatus.CLOSED || next == TicketStatus.IN_PROGRESS;
            case CLOSED      -> false;
        };
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TicketStatus getStatus() { return status; }
    public TicketPriority getPriority() { return priority; }
    public Instant getCreatedAt() { return createdAt; }
}