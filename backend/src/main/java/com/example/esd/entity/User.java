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

    /** Login username, e.g. MT2026001. */
    @Column(name = "roll_no", nullable = false, unique = true)
    private String rollNo;

    /** first_name.second_name@gmail.com; also how a Google sign-in finds the student. */
    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String name;

    public User(String rollNo, String name, String email) {
        this.rollNo = rollNo;
        this.name = name;
        this.email = email;
    }
}
