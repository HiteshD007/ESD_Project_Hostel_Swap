package com.example.esd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Single-row table holding the college-controlled settings. */
@Entity
@Table(name = "app_settings")
@Getter @Setter
public class AppSettings {
    public static final short SINGLETON_ID = 1;

    @Id
    private Short id = SINGLETON_ID;

    /** After this instant no requests can be raised or accepted. Null means no end date yet. */
    private Instant requestDeadline;

    @Column(length = 500)
    private String announcement;

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(length = 30)
    private String updatedBy;

    public boolean isWindowOpen(Instant now) {
        return requestDeadline == null || now.isBefore(requestDeadline);
    }
}
