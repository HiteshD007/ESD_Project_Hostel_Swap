package com.example.esd.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String frontendUrl,
        List<String> corsOrigins,
        Jwt jwt,
        Google google) {

    /** accessTokenMinutes: life of the JWT sent on every call; refreshTokenDays: how long you stay signed in. */
    public record Jwt(String secret, long accessTokenMinutes, long refreshTokenDays) {}

    /** Google OAuth client (Google Cloud console). Google sign-in is on only when clientId is set. */
    public record Google(String clientId, String clientSecret) {}
}
