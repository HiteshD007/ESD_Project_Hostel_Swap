package com.example.esd.entity;

import java.util.Arrays;
import java.util.Optional;

public enum Hostel {
    LILAVATI("Lilavati", "L"),
    BHASKARA("Bhaskara", "B");

    public final String displayName;
    /** Prefix used in room codes, e.g. L103A. */
    public final String code;

    Hostel(String displayName, String code) {
        this.displayName = displayName;
        this.code = code;
    }

    /** Accepts "LILAVATI", "Lilavati" or "L". */
    public static Optional<Hostel> parse(String s) {
        if (s == null) return Optional.empty();
        String v = s.trim();
        return Arrays.stream(values())
                .filter(h -> h.name().equalsIgnoreCase(v) || h.code.equalsIgnoreCase(v))
                .findFirst();
    }
}
