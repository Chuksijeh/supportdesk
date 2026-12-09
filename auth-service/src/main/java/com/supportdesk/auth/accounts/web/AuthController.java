package com.supportdesk.auth.accounts.web;

import com.supportdesk.auth.accounts.application.RegisterCommand;
import com.supportdesk.auth.accounts.application.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
class AuthController {

    private final RegistrationService registration;

    AuthController(RegistrationService registration) {
        this.registration = registration;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        var account = registration.register(new RegisterCommand(request.email(), request.password()));
        return AccountResponse.from(account);
    }
}