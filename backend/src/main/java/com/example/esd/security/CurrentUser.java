package com.example.esd.security;

import com.example.esd.entity.User;
import com.example.esd.exception.ApiException;
import com.example.esd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Resolves the logged-in user from the JWT subject (users.id). */
@Component
@RequiredArgsConstructor
public class CurrentUser {
    private final UserRepository users;

    public User get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "Not logged in");
        return users.findById(UUID.fromString(auth.getName()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account no longer exists"));
    }
}
