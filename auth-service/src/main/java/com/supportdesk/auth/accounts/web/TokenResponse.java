package com.supportdesk.auth.accounts.web;

import com.supportdesk.auth.accounts.application.IssuedToken;

import java.time.Instant;

public record TokenResponse(String accessToken, String tokenType, Instant expiresAt) {

    public static TokenResponse bearer(IssuedToken token) {
        return new TokenResponse(token.value(), "Bearer", token.expiresAt());
    }
}