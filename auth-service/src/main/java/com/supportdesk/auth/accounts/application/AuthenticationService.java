package com.supportdesk.auth.accounts.application;

import com.supportdesk.auth.accounts.domain.UserAccount;
import com.supportdesk.auth.accounts.domain.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuer tokenIssuer;
    private final String dummyHash;

    public AuthenticationService(UserAccountRepository repository,
                                 PasswordEncoder passwordEncoder,
                                 TokenIssuer tokenIssuer) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.tokenIssuer = tokenIssuer;
        // used to burn the same CPU time when the email is unknown
        this.dummyHash = passwordEncoder.encode("unused-password-for-timing-equalisation");
    }

    // Deliberately NOT @Transactional: BCrypt takes ~100ms and we must not hold a
    // database connection while hashing.
    public IssuedToken login(LoginCommand command) {
        var account = findAccount(command.email());

        var hashToCheck = account.map(UserAccount::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(command.password(), hashToCheck);

        if (account.isEmpty() || !passwordMatches || !account.get().isEnabled()) {
            throw new InvalidCredentialsException();
        }
        return tokenIssuer.issue(account.get());
    }

    private java.util.Optional<UserAccount> findAccount(String rawEmail) {
        try {
            return repository.findByEmail(UserAccount.normalizeEmail(rawEmail));
        } catch (IllegalArgumentException malformedEmail) {
            return java.util.Optional.empty();
        }
    }
}