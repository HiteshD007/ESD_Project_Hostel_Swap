package com.example.esd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** A way to sign in: a password ("credential") or a Microsoft account ("microsoft"). */
@Entity
@Table(name = "accounts")
@Getter @Setter @NoArgsConstructor
public class Account extends Timestamps {
    public static final String CREDENTIAL = "credential";
    public static final String MICROSOFT = "microsoft";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "provider_id", nullable = false)
    private String providerId;

    /** Microsoft object id, or the roll number for credential accounts. */
    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "access_token")
    private String accessToken;

    @Column(name = "refresh_token")
    private String refreshToken;

    @Column(name = "id_token")
    private String idToken;

    @Column(name = "access_token_expires_at")
    private Instant accessTokenExpiresAt;

    @Column(name = "refresh_token_expires_at")
    private Instant refreshTokenExpiresAt;

    private String scope;

    public static Account credential(User user, String passwordHash) {
        Account a = new Account();
        a.user = user;
        a.providerId = CREDENTIAL;
        a.accountId = user.getRollNo();
        a.passwordHash = passwordHash;
        return a;
    }
}
