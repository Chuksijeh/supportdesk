package com.supportdesk.ticket.tickets.web;

import com.supportdesk.ticket.tickets.application.Requester;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

final class Requesters {

    private Requesters() {}

    static Requester from(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        boolean staff = roles != null && (roles.contains("AGENT") || roles.contains("ADMIN"));
        return new Requester(UUID.fromString(jwt.getSubject()), staff);
    }
}