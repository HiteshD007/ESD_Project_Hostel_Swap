package com.example.esd.service;

import com.example.esd.config.AppProperties;
import com.example.esd.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JwtService {
    private final JwtEncoder encoder;
    private final AppProperties props;

    public String issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("hostel-swap")
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(props.jwt().accessTokenMinutes())))
                .claim("rollNo", user.getRollNo())
                .claim("name", user.getName())
                .claim("roles", List.of(user.getRole().name()));
        if (user.getEmail() != null) claims.claim("email", user.getEmail()); // NULL when the sheet has no email
        // still on the emailed random password: the API only allows changing it (PasswordChangeInterceptor)
        if (user.isMustChangePassword()) claims.claim(com.example.esd.security.PasswordChangeInterceptor.CLAIM, true);
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();
    }
}
