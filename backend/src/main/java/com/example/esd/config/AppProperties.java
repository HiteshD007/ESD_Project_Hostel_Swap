package com.example.esd.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String frontendUrl,
        List<String> corsOrigins,
        String allowedEmailDomain,
        Jwt jwt,
        Seed seed,
        Microsoft microsoft) {

    /** accessTokenMinutes: life of the JWT sent on every call; refreshTokenDays: how long you stay signed in. */
    public record Jwt(String secret, long accessTokenMinutes, long refreshTokenDays) {}

    /** Azure app registration. Microsoft sign-in is on only when clientId is set. */
    public record Microsoft(String clientId, String clientSecret, String tenantId) {}

    /**
     * file: allocation sheet to load on an empty database ("file:data/allocation.csv"); blank = admin only.
     * defaultPassword: one shared password for seeded students (tests/demo only); blank = random per student.
     * adminPassword: blank = a random one is generated and printed once in the log.
     */
    public record Seed(boolean enabled, String file, String defaultPassword, String adminRollNo,
                       String adminEmail, String adminPassword) {}

    /** True if the email belongs to the college domain, e.g. someone@iiitb.ac.in. */
    public boolean isCollegeEmail(String email) {
        return email != null && email.toLowerCase().endsWith("@" + allowedEmailDomain.toLowerCase());
    }
}
