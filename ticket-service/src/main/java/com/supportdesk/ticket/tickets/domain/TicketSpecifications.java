package com.supportdesk.ticket.tickets.domain;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.UUID;

public final class TicketSpecifications {

    private TicketSpecifications() {}

    public static Specification<Ticket> withFilters(
            TicketStatus status, TicketPriority priority, UUID reporterId) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (reporterId != null) {
                predicates.add(cb.equal(root.get("reporterId"), reporterId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}