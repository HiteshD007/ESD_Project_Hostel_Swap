package com.example.esd.entity;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A room as the college writes it: block letter, three digits (first = floor), optional side letter.
 * e.g. L103A = Lilavati, floor 1, room "103A";  B568A = Bhaskara, floor 5, room "568A".
 */
public record RoomCode(Hostel hostel, int floor, String room) {
    private static final Pattern CODE = Pattern.compile("^([LB])\\s*-?\\s*((\\d)\\d{2}[A-Z]?)$", Pattern.CASE_INSENSITIVE);

    /** Parses "L103A", "b-568a" or "L 103". */
    public static Optional<RoomCode> parse(String code) {
        if (code == null) return Optional.empty();
        Matcher m = CODE.matcher(code.trim());
        if (!m.matches()) return Optional.empty();
        return Hostel.parse(m.group(1)).map(h -> new RoomCode(h, Integer.parseInt(m.group(3)), m.group(2).toUpperCase()));
    }
}
