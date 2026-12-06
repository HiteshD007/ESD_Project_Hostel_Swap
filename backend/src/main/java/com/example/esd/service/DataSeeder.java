package com.example.esd.service;

import com.example.esd.config.AppProperties;
import com.example.esd.entity.*;
import com.example.esd.repository.AccountRepository;
import com.example.esd.repository.RoomAllocationRepository;
import com.example.esd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * On an empty database: loads the allocation sheet (SEED_FILE, "Rooms for MT2026,Name,Roll Number").
 * Every student gets the email first_name.second_name@gmail.com and the same password (SEED_STUDENT_PASSWORD).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {
    private final AppProperties props;
    private final UserRepository users;
    private final AccountRepository accounts;
    private final RoomAllocationRepository allocations;
    private final PasswordEncoder encoder;
    private final ResourceLoader resources;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (!props.seed().enabled() || users.count() > 0) return;
        String file = props.seed().file();
        if (file == null || file.isBlank()) {
            log.warn("No SEED_FILE set: the database has no students");
            return;
        }
        Resource sheet = resources.getResource(file.trim());
        if (!sheet.exists()) {
            log.warn("SEED_FILE {} not found; no students seeded", file);
            return;
        }
        try (Reader in = new InputStreamReader(sheet.getInputStream(), StandardCharsets.UTF_8)) {
            int n = seed(CsvUtil.read(in));
            log.info("Seeded {} students from {}. Email: first.second@{}, password: SEED_STUDENT_PASSWORD",
                    n, file, props.seed().emailDomain());
        }
    }

    /** Header row, then one student per row. Columns are found by header: room*, name, roll*. */
    private int seed(List<List<String>> lines) {
        if (lines.isEmpty()) throw new IllegalStateException("The seed file is empty");
        List<String> header = lines.getFirst();
        int room = -1, name = -1, roll = -1;
        for (int i = 0; i < header.size(); i++) {
            String h = header.get(i).toLowerCase().replaceAll("[^a-z]", "");
            if (h.startsWith("room")) room = i;
            else if (h.startsWith("roll")) roll = i;
            else if (h.equals("name")) name = i;
        }
        if (room < 0 || name < 0 || roll < 0) {
            throw new IllegalStateException("The seed file needs room, name and roll number columns, e.g. \"Rooms for MT2026,Name,Roll Number\"");
        }

        String hash = encoder.encode(props.seed().defaultPassword()); // one hash: same password for everyone
        Set<String> emails = new HashSet<>();
        int count = 0;
        for (int i = 1; i < lines.size(); i++) {
            List<String> c = lines.get(i);
            String code = get(c, room), studentName = get(c, name), rollNo = get(c, roll).toUpperCase();
            if (code.isEmpty() && studentName.isEmpty() && rollNo.isEmpty()) continue;
            RoomCode rc = RoomCode.parse(code)
                    .orElseThrow(() -> new IllegalStateException("Seed row " + c + ": room '" + code + "' is not like L103A or B568A"));
            if (studentName.isEmpty() || rollNo.isEmpty()) throw new IllegalStateException("Seed row " + c + ": name and roll number are required");

            User u = users.save(new User(rollNo, studentName, email(studentName, emails)));
            accounts.save(Account.credential(u, hash));
            allocations.save(new RoomAllocation(u, rc.hostel(), rc.floor(), rc.room()));
            count++;
        }
        return count;
    }

    /**
     * "Anurag Sharma" -> anurag.sharma@gmail.com (first two words, letters only, lower case).
     * A one-word name gives anurag@gmail.com. A repeated address gets a number: anurag.sharma2@gmail.com.
     */
    public String email(String name, Set<String> taken) {
        List<String> words = Arrays.stream(name.toLowerCase().split("\\s+"))
                .map(w -> w.replaceAll("[^a-z]", "")).filter(w -> !w.isEmpty()).limit(2).toList();
        String local = words.isEmpty() ? "student" : String.join(".", words);
        String domain = "@" + props.seed().emailDomain();
        String email = local + domain;
        for (int n = 2; !taken.add(email); n++) email = local + n + domain;
        return email;
    }

    private static String get(List<String> c, int i) {
        return i < c.size() ? c.get(i).trim() : "";
    }
}
