package com.supportdesk.auth.accounts.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserAccountTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void registrationNormalizesEmailAndGrantsCustomerRole() {
        var account = UserAccount.register("  Chuks@Example.COM ", "$2a$hash", NOW);

        assertThat(account.getEmail()).isEqualTo("chuks@example.com");
        assertThat(account.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(account.isEnabled()).isTrue();
        assertThat(account.getId()).isNotNull();
        assertThat(account.getCreatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "no-at-sign"})
    void invalidEmailIsRejected(String email) {
        assertThatThrownBy(() -> UserAccount.register(email, "$2a$hash", NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}