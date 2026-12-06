package com.example.esd.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String frontendUrl,
        List<String> corsOrigins,
        Jwt jwt,
        Seed seed,
        Google google) {

    /** accessTokenMinutes: life of the JWT sent on every call; refreshTokenDays: how long you stay signed in. */
    public record Jwt(String secret, long accessTokenMinutes, long refreshTokenDays) {}

    /** Google OAuth client (Google Cloud console). Google sign-in is on only when clientId is set. */
    public record Google(String clientId, String clientSecret) {}

    /**
     * file: allocation sheet loaded into an empty database ("file:data/allocation.csv").
     * defaultPassword: the password every seeded student gets.
     * emailDomain: seeded emails are first_name.second_name@emailDomain.
     */
    public record Seed(boolean enabled, String file, String defaultPassword, String emailDomain) {}
}
