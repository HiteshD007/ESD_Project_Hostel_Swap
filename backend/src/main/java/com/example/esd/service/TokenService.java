package com.example.esd.service;

import com.example.esd.config.AppProperties;
import com.example.esd.dto.Dtos.LoginResponse;
import com.example.esd.dto.Mapper;
import com.example.esd.entity.RefreshToken;
import com.example.esd.entity.User;
import com.example.esd.exception.ApiException;
import com.example.esd.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Access token  = short-lived JWT (JwtService), sent on every API call.
 * Refresh token = long-lived random string, only sent to /api/auth/refresh to get a new pair.
 * Used refresh tokens are revoked and replaced (rotation), so each one works once.
 */
@Service
@RequiredArgsConstructor
public class TokenService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JwtService jwt;
    private final RefreshTokenRepository refreshTokens;
    private final AppProperties props;
    private final Mapper mapper;

    /** New access + refresh token for a user who just proved who they are. */
    @Transactional
    public LoginResponse issue(User user) {
        Instant now = Instant.now();
        refreshTokens.deleteDeadForUser(user.getId(), now);
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.saveAndFlush(new RefreshToken(user, hash(refresh), now.plus(Duration.ofDays(props.jwt().refreshTokenDays()))));
        long accessSeconds = props.jwt().accessTokenMinutes() * 60;
        return new LoginResponse(jwt.issue(user), refresh, "Bearer", accessSeconds, mapper.user(user));
    }

    /** Swap a valid refresh token for a new pair; the old refresh token stops working. */
    @Transactional
    public LoginResponse refresh(String refreshToken) {
        RefreshToken t = find(refreshToken);
        if (t == null || !t.isUsable(Instant.now())) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Session expired. Please sign in again.");
        }
        t.setRevokedAt(Instant.now());
        return issue(t.getUser());
    }

    /** Logout: this refresh token can no longer be used. Unknown tokens are ignored. */
    @Transactional
    public void revoke(String refreshToken) {
        RefreshToken t = find(refreshToken);
        if (t != null && t.getRevokedAt() == null) t.setRevokedAt(Instant.now());
    }

    /** Log the user out everywhere (e.g. after a password change). */
    @Transactional
    public void revokeAll(User user) {
        refreshTokens.revokeAllForUser(user.getId(), Instant.now());
    }

    /** Sign out many users at once. Run it last in a transaction: it flushes and clears loaded entities. */
    @Transactional
    public void revokeAll(java.util.Collection<java.util.UUID> userIds) {
        if (!userIds.isEmpty()) refreshTokens.revokeAllForUsers(userIds, Instant.now());
    }

    private RefreshToken find(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) return null;
        return refreshTokens.lockByHash(hash(refreshToken.trim())).orElse(null);
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
