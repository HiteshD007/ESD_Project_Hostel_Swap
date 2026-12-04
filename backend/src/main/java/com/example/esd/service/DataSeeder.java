package com.example.esd.service;

import com.example.esd.config.AppProperties;
import com.example.esd.dto.Dtos.Credential;
import com.example.esd.dto.Dtos.ImportResult;
import com.example.esd.entity.Account;
import com.example.esd.entity.Role;
import com.example.esd.entity.User;
import com.example.esd.repository.AccountRepository;
import com.example.esd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * First start on an empty database: creates the hostel-office admin and, if SEED_FILE points to the college
 * sheet, the students. The sheet is never in git: on a server leave SEED_FILE empty and upload it from
 * Admin → Import / export instead.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {
    private final AppProperties props;
    private final UserRepository users;
    private final AccountRepository accounts;
    private final ImportService importer;
    private final PasswordEncoder encoder;
    private final ResourceLoader resources;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!props.seed().enabled() || users.count() > 0) return;
        createAdmin();
        String file = props.seed().file();
        if (file == null || file.isBlank()) {
            log.info("No SEED_FILE set: upload the allocation sheet from Admin → Import / export");
            return;
        }
        Resource sheet = resources.getResource(file.trim());
        if (!sheet.exists()) {
            log.warn("SEED_FILE {} not found; no students seeded", file);
            return;
        }
        String shared = props.seed().defaultPassword();
        try (Reader in = new InputStreamReader(sheet.getInputStream(), StandardCharsets.UTF_8)) {
            if (shared != null && !shared.isBlank()) {
                ImportResult r = importer.importAllocation(in, encoder.encode(shared));
                log.info("Seeded {} students with the shared SEED_STUDENT_PASSWORD (demo/tests only)", r.created());
            } else {
                ImportResult r = importer.importAllocation(in);
                Path out = writeCredentials(r);
                log.warn("Seeded {} students with random passwords. Their passwords are in {} - email them, then delete the file.",
                        r.created(), out.toAbsolutePath());
            }
        }
    }

    private void createAdmin() {
        String password = props.seed().adminPassword();
        boolean generated = password == null || password.isBlank();
        if (generated) password = PasswordGenerator.generate();
        User admin = users.save(new User(props.seed().adminRollNo(), "Hostel Office", props.seed().adminEmail(), Role.ADMIN));
        accounts.save(Account.credential(admin, encoder.encode(password)));
        if (generated) {
            log.warn("Created admin '{}' with generated password: {}  (shown once; change it under Account, or set ADMIN_PASSWORD)",
                    admin.getRollNo(), password);
        } else {
            log.info("Created admin account '{}'", admin.getRollNo());
        }
    }

    /** seed-credentials-<time>.csv in the working directory (git-ignored). */
    private Path writeCredentials(ImportResult r) throws java.io.IOException {
        StringBuilder sb = new StringBuilder("room,name,roll_no,email,password\n");
        for (Credential c : r.credentials()) {
            sb.append(String.join(",", c.room(), CsvUtil.escape(c.name()), c.rollNo(),
                    c.email() == null ? "" : c.email(), c.password())).append('\n');
        }
        Path out = Path.of("seed-credentials-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".csv");
        Files.writeString(out, sb.toString());
        return out;
    }
}
