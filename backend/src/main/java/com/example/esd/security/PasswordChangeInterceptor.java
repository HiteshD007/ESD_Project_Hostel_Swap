package com.example.esd.security;

import com.example.esd.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * A student still on the emailed password (access token claim mustChangePassword=true) may only read
 * their profile and change the password. Everything else gets 403 until they do.
 */
@Component
public class PasswordChangeInterceptor implements HandlerInterceptor {
    public static final String CLAIM = "mustChangePassword";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt
                && Boolean.TRUE.equals(jwt.getToken().getClaimAsBoolean(CLAIM))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Please change your password first (Account page).");
        }
        return true;
    }
}
