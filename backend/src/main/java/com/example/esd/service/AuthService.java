package com.example.esd.service;

import com.example.esd.config.AppProperties;
import com.example.esd.dto.Dtos.ChangePasswordRequest;
import com.example.esd.dto.Dtos.Credential;
import com.example.esd.entity.RoomAllocation;
import com.example.esd.dto.Dtos.LoginRequest;
import com.example.esd.dto.Dtos.LoginResponse;
import com.example.esd.entity.Account;
import com.example.esd.entity.Role;
import com.example.esd.entity.User;
import com.example.esd.exception.ApiException;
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
    private final com.example.esd.repository.RoomAllocationRepository allocations;
    private final AppProperties props;

    /** Username is the roll number (e.g. MT2026XXX) or the college email; checked against the 'credential' account. */
    @Transactional
    public LoginResponse login(LoginRequest body) {
        String id = body.username().trim();
        if (id.contains("@") && !props.isCollegeEmail(id)) {
            throw new BadCredentialsException("Use your @" + props.allowedEmailDomain() + " email");
        }
        User user = (id.contains("@") ? users.findByEmailIgnoreCase(id) : users.findByRollNoIgnoreCase(id))
                .filter(u -> accounts.findByUserAndProviderId(u, Account.CREDENTIAL)
                        .map(a -> encoder.matches(body.password(), a.getPasswordHash())).orElse(false))
                .orElseThrow(() -> new BadCredentialsException("Wrong roll number/email or password"));
        if (body.role() != null && body.role() != user.getRole()) {
            throw new BadCredentialsException(body.role() == Role.ADMIN
                    ? "This is not an admin account. Use Student login."
                    : "This is an admin account. Use Admin login.");
        }
        return tokens.issue(user);
    }

    /** Admin: give a student a new random password (must be changed on next login) and sign them out everywhere. */
    @Transactional
    public Credential resetPassword(String rollNo) {
        User u = users.findByRollNoIgnoreCase(rollNo.trim())
                .filter(x -> x.getRole() == Role.STUDENT)
                .orElseThrow(() -> ApiException.notFound("Student " + rollNo));
        String plain = PasswordGenerator.generate();
        Account acc = accounts.findByUserAndProviderId(u, Account.CREDENTIAL).orElse(null);
        String hash = PasswordGenerator.hashTemporary(plain);
        if (acc == null) accounts.save(Account.credential(u, hash));
        else acc.setPasswordHash(hash);
        u.setMustChangePassword(true);
        tokens.revokeAll(u);
        String room = allocations.findByUserId(u.getId()).map(RoomAllocation::label).orElse(null);
        return new Credential(room, u.getName(), u.getRollNo(), u.getEmail(), plain);
    }

    /**
     * Changes the password, or sets one for a Microsoft-only user (no current password needed then).
     * Every other session is signed out; this one gets a fresh token pair.
     */
    @Transactional
    public LoginResponse changePassword(User me, ChangePasswordRequest body) {
        Account acc = accounts.findByUserAndProviderId(me, Account.CREDENTIAL).orElse(null);
        if (acc == null) {
            accounts.save(Account.credential(me, encoder.encode(body.newPassword())));
        } else {
            if (body.currentPassword() == null || !encoder.matches(body.currentPassword(), acc.getPasswordHash())) {
                throw ApiException.bad("Current password is wrong");
            }
            if (encoder.matches(body.newPassword(), acc.getPasswordHash())) throw ApiException.bad("Choose a password different from the current one");
            acc.setPasswordHash(encoder.encode(body.newPassword()));
        }
        me.setMustChangePassword(false);
        users.save(me);
        tokens.revokeAll(me);
        return tokens.issue(me);
    }
}
