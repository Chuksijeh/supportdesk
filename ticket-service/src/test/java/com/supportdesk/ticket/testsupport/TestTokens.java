package com.supportdesk.ticket.testsupport;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

public final class TestTokens {

    private TestTokens() {}

    public static RequestPostProcessor customer(UUID userId) {
        return token(userId, "CUSTOMER");
    }

    public static RequestPostProcessor agent(UUID userId) {
        return token(userId, "AGENT");
    }

    private static RequestPostProcessor token(UUID userId, String role) {
        return jwt()
                .jwt(j -> j.subject(userId.toString()).claim("roles", List.of(role)))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}