package com.example.esd.service;

import com.example.esd.dto.Dtos.LoginRequest;
import com.example.esd.dto.Dtos.LoginResponse;
import com.example.esd.entity.Account;
import com.example.esd.entity.User;
import com.example.esd.repository.AccountRepository;
import com.example.esd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    /** Username is the roll number (e.g. MT2026XXX) or the email (first.second@gmail.com); checked against the 'credential' account. */
    @Transactional
    public LoginResponse login(LoginRequest body) {
        String id = body.username().trim();
        User user = (id.contains("@") ? users.findByEmailIgnoreCase(id) : users.findByRollNoIgnoreCase(id))
                .filter(u -> accounts.findByUserAndProviderId(u, Account.CREDENTIAL)
                        .map(a -> encoder.matches(body.password(), a.getPasswordHash())).orElse(false))
                .orElseThrow(() -> new BadCredentialsException("Wrong roll number/email or password"));
        return tokens.issue(user);
    }

}
