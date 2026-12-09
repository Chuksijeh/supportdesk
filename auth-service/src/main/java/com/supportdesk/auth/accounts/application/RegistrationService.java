package com.supportdesk.auth.accounts.application;

import com.supportdesk.auth.accounts.domain.UserAccount;
import com.supportdesk.auth.accounts.domain.UserAccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class RegistrationService {

    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public RegistrationService(UserAccountRepository repository, PasswordEncoder passwordEncoder, Clock clock) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public UserAccount register(RegisterCommand command) {
        var email = UserAccount.normalizeEmail(command.email());
        if (repository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        var account = UserAccount.register(email, passwordEncoder.encode(command.password()), clock.instant());
        try {
            return repository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            // lost a race with a concurrent registration: the unique constraint is the real guard
            throw new EmailAlreadyRegisteredException();
        }
    }
}