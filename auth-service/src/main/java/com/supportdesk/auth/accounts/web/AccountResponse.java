package com.supportdesk.auth.accounts.web;

import com.supportdesk.auth.accounts.domain.Role;
import com.supportdesk.auth.accounts.domain.UserAccount;

import java.time.Instant;
import java.util.UUID;

public record AccountResponse(UUID id, String email, Role role, Instant createdAt) {

    public static AccountResponse from(UserAccount account) {
        return new AccountResponse(account.getId(), account.getEmail(), account.getRole(), account.getCreatedAt());
    }
}