package com.example.esd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User extends Timestamps {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Login username for students, e.g. MT2025001. */
    @Column(name = "roll_no", nullable = false, unique = true)
    private String rollNo;

    /** College email; NULL when the allocation sheet has none. */
    @Column(unique = true)
    private String email;

    @Column(nullable = false)
    private String name;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.STUDENT;

    /** True while the student still has the random password from the import. */
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    public User(String rollNo, String name, String email, Role role) {
        this.rollNo = rollNo;
        this.name = name;
        this.email = email;
        this.role = role;
    }
}
