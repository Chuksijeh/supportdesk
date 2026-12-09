package com.supportdesk.auth.accounts.web;

import com.supportdesk.auth.accounts.application.AuthenticationService;
import com.supportdesk.auth.accounts.application.LoginCommand;
import com.supportdesk.auth.accounts.application.RegisterCommand;
import com.supportdesk.auth.accounts.application.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
class AuthController {

    private final RegistrationService registration;
    private final AuthenticationService authentication;

    AuthController(RegistrationService registration, AuthenticationService authentication) {
        this.registration = registration;
        this.authentication = authentication;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        var account = registration.register(new RegisterCommand(request.email(), request.password()));
        return AccountResponse.from(account);
    }

    @PostMapping("/login")
    ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        var token = authentication.login(new LoginCommand(request.email(), request.password()));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())   // tokens must never be cached by proxies or browsers
                .body(TokenResponse.bearer(token));
    }
}