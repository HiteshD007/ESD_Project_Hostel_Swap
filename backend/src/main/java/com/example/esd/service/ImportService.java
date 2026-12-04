package com.example.esd.service;

import com.example.esd.config.AppProperties;
import com.example.esd.dto.Dtos.ImportResult;
import com.example.esd.entity.*;
import com.example.esd.exception.ApiException;
import com.example.esd.repository.AccountRepository;
import com.example.esd.repository.ChangeRequestRepository;
import com.example.esd.repository.RoomAllocationRepository;
import com.example.esd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.Reader;
import java.util.*;

/**
 * Loads the college allocation sheet into users + hostel_room_allocation.
 *
 * Columns are found by their header, in any order:
 *   room   "Rooms for MT2026" / "Room" / "room_code"  e.g. L103A   (required)
 *   name   "Name"                                                   (required)
 *   roll   "Roll Number" / "roll_no"                                (required)
 *   email  "Email"                                                  (optional)
 * So the sheet the college sends ("Rooms for MT2026,Name,Roll Number") imports as is.
 * Students are matched by roll number. Each NEW student gets their own random password (must be changed on first
 * login); the plain passwords are returned once in {@link ImportResult#credentials()} for emailing, never stored.
 */
@Service
@RequiredArgsConstructor
public class ImportService {
    public static final String EXPORT_HEADER = "room,name,roll_no,email";

    private final UserRepository users;
    private final AccountRepository accounts;
    private final RoomAllocationRepository allocations;
    private final ChangeRequestRepository requests;
    private final AppProperties props;
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;

    private record Row(int line, String roll, String name, String email, RoomCode room) {}

    private record Columns(int room, int name, int roll, int email) {
        static Columns of(List<String> header) {
            int room = -1, name = -1, roll = -1, email = -1;
            for (int i = 0; i < header.size(); i++) {
                String h = header.get(i).trim().toLowerCase().replaceAll("[^a-z]", "");
                if (h.startsWith("room")) room = i;
                else if (h.startsWith("roll")) roll = i;
                else if (h.contains("email") || h.equals("mail")) email = i;
                else if (h.equals("name") || h.equals("studentname") || h.equals("fullname")) name = i;
            }
            if (room < 0 || name < 0 || roll < 0) {
                throw ApiException.bad("The first row must be the header with room, name and roll number columns, "
                        + "e.g. \"Rooms for MT2026,Name,Roll Number\"");
            }
            return new Columns(room, name, roll, email);
        }

        String get(List<String> c, int i) {
            return i >= 0 && i < c.size() ? c.get(i).trim() : "";
        }
    }

    /** Admin upload: random password per new student. */
    @Transactional
    public ImportResult importAllocation(Reader in) throws IOException {
        return importAllocation(in, null);
    }

    /**
     * sharedPasswordHash: one hash for every new student (tests / local demo only), or null for a random
     * password per student.
     */
    @Transactional
    public ImportResult importAllocation(Reader in, String sharedPasswordHash) throws IOException {
        List<List<String>> lines = CsvUtil.read(in);
        if (lines.isEmpty()) throw ApiException.bad("The file is empty");
        Columns col = Columns.of(lines.getFirst());

        List<String> errors = new ArrayList<>();
        List<Row> rows = new ArrayList<>();
        Set<String> rolls = new HashSet<>(), emails = new HashSet<>(), rooms = new HashSet<>();
        for (int i = 1; i < lines.size(); i++) {
            List<String> c = lines.get(i);
            int n = i; // data row number (header not counted)
            String roll = col.get(c, col.roll()).toUpperCase(), name = col.get(c, col.name());
            String email = col.get(c, col.email()).toLowerCase(), code = col.get(c, col.room());
            if (roll.isEmpty() && name.isEmpty() && code.isEmpty()) continue; // blank line
            Optional<RoomCode> room = RoomCode.parse(code);
            if (roll.isEmpty() || name.isEmpty()) errors.add("Row " + n + ": roll number and name are required");
            else if (room.isEmpty()) errors.add("Row " + n + ": room '" + code + "' is not like L103A or B568A");
            else if (!email.isEmpty() && !props.isCollegeEmail(email)) errors.add("Row " + n + ": " + email + " is not a college email");
            else if (!rolls.add(roll)) errors.add("Row " + n + ": duplicate roll number " + roll);
            else if (!email.isEmpty() && !emails.add(email)) errors.add("Row " + n + ": duplicate email " + email);
            else if (!rooms.add(room.get().hostel() + "/" + room.get().room())) errors.add("Row " + n + ": room " + code + " given twice");
            else rows.add(new Row(n, roll, name, email.isEmpty() ? null : email, room.get()));
        }
        if (!errors.isEmpty()) throw ApiException.bad("Nothing imported. Fix these rows: " + String.join("; ", errors));

        // bcrypt is deliberately slow (~0.1 s), so hash the new students' random passwords in parallel
        Map<String, String[]> newPasswords = new HashMap<>(); // roll -> {plain, hash}
        if (sharedPasswordHash == null) {
            rows.stream().filter(r -> users.findByRollNoIgnoreCase(r.roll()).isEmpty()).toList()
                    .parallelStream().map(r -> { String p = PasswordGenerator.generate(); return Map.entry(r.roll(), new String[]{p, encoder.encode(p)}); })
                    .toList().forEach(e -> newPasswords.put(e.getKey(), e.getValue()));
        }

        int created = 0, updated = 0;
        List<com.example.esd.dto.Dtos.Credential> credentials = new ArrayList<>();
        Map<Row, User> people = new LinkedHashMap<>();
        for (Row r : rows) {
            User u = users.findByRollNoIgnoreCase(r.roll()).orElse(null);
            if (r.email() != null) {
                Optional<User> byEmail = users.findByEmailIgnoreCase(r.email());
                if (byEmail.isPresent() && (u == null || !byEmail.get().getId().equals(u.getId()))) {
                    throw ApiException.bad("Row " + r.line() + ": email " + r.email() + " belongs to " + byEmail.get().getRollNo());
                }
            }
            if (u == null) {
                User fresh = new User(r.roll(), r.name(), r.email(), Role.STUDENT);
                String[] pw = newPasswords.get(r.roll());
                fresh.setMustChangePassword(pw != null);
                u = users.save(fresh);
                accounts.save(Account.credential(u, pw != null ? pw[1] : sharedPasswordHash));
                if (pw != null) credentials.add(new com.example.esd.dto.Dtos.Credential(
                        RoomAllocation.label(r.room().hostel(), r.room().room()), r.name(), r.roll(), r.email(), pw[0]));
                created++;
            } else {
                u.setName(r.name());
                if (r.email() != null) u.setEmail(r.email()); // the sheet has no email: keep the one on file
                updated++;
            }
            people.put(r, u);
        }

        // Re-allocate everyone in the sheet: remove their rows first so rooms can move between them.
        Set<UUID> moved = new HashSet<>();
        Map<UUID, RoomAllocation> old = new HashMap<>();
        for (User u : people.values()) allocations.findByUserId(u.getId()).ifPresent(a -> old.put(u.getId(), a));
        allocations.deleteAll(old.values());
        allocations.flush();
        for (var e : people.entrySet()) {
            Row r = e.getKey();
            User u = e.getValue();
            RoomCode room = r.room();
            allocations.findByHostelAndRoom(room.hostel(), room.room()).ifPresent(a -> {
                throw ApiException.bad("Row " + r.line() + ": room " + a.label() + " is held by " + a.getUser().getRollNo()
                        + ", who is not in this sheet");
            });
            RoomAllocation prev = old.get(u.getId());
            if (prev != null && (prev.getHostel() != room.hostel() || !prev.getRoom().equals(room.room()))) moved.add(u.getId());
            allocations.save(new RoomAllocation(u, room.hostel(), room.floor(), room.room()));
            allocations.flush();
        }
        if (!moved.isEmpty()) {
            for (ChangeRequest open : requests.findByCreatedByIdInAndStatus(moved, RequestStatus.PENDING)) {
                open.resolve(RequestStatus.CLOSED);
            }
        }
        return new ImportResult(rows.size(), created, updated, moved.size(), errors, credentials);
    }

    /** Current allocation in the same layout as the college sheet, plus email. Can be imported back. */
    @Transactional(readOnly = true)
    public String exportAllocation() {
        StringBuilder sb = new StringBuilder(EXPORT_HEADER).append('\n');
        for (RoomAllocation a : allocations.findAllWithUser()) {
            User u = a.getUser();
            sb.append(String.join(",", a.label(), CsvUtil.escape(u.getName()), CsvUtil.escape(u.getRollNo()),
                    u.getEmail() == null ? "" : CsvUtil.escape(u.getEmail()))).append('\n');
        }
        return sb.toString();
    }
}
