package com.example.esd.controller;

import com.example.esd.config.AppProperties;
import com.example.esd.dto.Dtos.*;
import com.example.esd.security.CurrentUser;
import com.example.esd.service.AuthService;
import com.example.esd.service.QueryService;
import com.example.esd.service.TokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;
    private final TokenService tokens;
    private final QueryService query;
    private final CurrentUser current;
    private final AppProperties props;
    private final ObjectProvider<ClientRegistrationRepository> registrations;

    /** Roll number or college email plus password. */
    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest body) {
        return auth.login(body);
    }

    /** Expired access token? Send the refresh token, get a new pair. The old refresh token stops working. */
    @PostMapping("/auth/refresh")
    public LoginResponse refresh(@Valid @RequestBody RefreshRequest body) {
        return tokens.refresh(body.refreshToken());
    }

    /** Sign out: the refresh token is revoked (the access token simply runs out within minutes). */
    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshRequest body) {
        if (body != null) tokens.revoke(body.refreshToken());
        return ResponseEntity.noContent().build();
    }

    /** Which login buttons the frontend should show. */
    @GetMapping("/auth/providers")
    public AuthProviders providers() {
        boolean ms = registrations.getIfAvailable() != null;
        return new AuthProviders(true, ms, ms ? "/oauth2/authorization/microsoft" : null, props.allowedEmailDomain());
    }

    @GetMapping("/me")
    public UserDto me() {
        return query.me(current.get());
    }

    @GetMapping("/me/dashboard")
    public Dashboard dashboard() {
        return query.dashboard(current.get());
    }

    /** Returns a new token pair: all other sessions of this user are signed out. */
    @PutMapping("/me/password")
    public LoginResponse changePassword(@Valid @RequestBody ChangePasswordRequest body) {
        return auth.changePassword(current.get(), body);
    }
}
