package com.supportdesk.auth.accounts.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_accounts")
public class UserAccount {

    @Id
    private UUID id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private Long version;   // wrapper type: null means "new" to Spring Data

    protected UserAccount() {
        // required by JPA
    }

    private UserAccount(String email, String passwordHash, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = Role.CUSTOMER;
        this.enabled = true;
        this.createdAt = createdAt;
    }

    /** Self-registration always yields a CUSTOMER. Takes an already-hashed password. */
    public static UserAccount register(String email, String passwordHash, Instant now) {
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        Objects.requireNonNull(now, "now must not be null");
        return new UserAccount(normalizeEmail(email), passwordHash, now);
    }

    public static String normalizeEmail(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("email is not valid");
        }
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
}