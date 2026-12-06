package com.example.esd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** A way to sign in: a password ("credential") or a Google account ("google"). */
@Entity
@Table(name = "accounts")
@Getter @Setter @NoArgsConstructor
public class Account extends Timestamps {
    public static final String CREDENTIAL = "credential";
    public static final String GOOGLE = "google";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "provider_id", nullable = false)
    private String providerId;

    /** Google subject id, or the roll number for credential accounts. */
    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "password_hash")
    private String passwordHash;

    public static Account credential(User user, String passwordHash) {
        return of(user, CREDENTIAL, user.getRollNo(), passwordHash);
    }

    public static Account google(User user, String subject) {
        return of(user, GOOGLE, subject, null);
    }

    private static Account of(User user, String provider, String accountId, String passwordHash) {
        Account a = new Account();
        a.user = user;
        a.providerId = provider;
        a.accountId = accountId;
        a.passwordHash = passwordHash;
        return a;
    }
}
