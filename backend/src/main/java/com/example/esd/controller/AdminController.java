package com.example.esd.controller;

import com.example.esd.config.AppProperties;
import com.example.esd.dto.Dtos.*;
import com.example.esd.entity.RequestStatus;
import com.example.esd.exception.ApiException;
import com.example.esd.security.CurrentUser;
import com.example.esd.service.ImportService;
import com.example.esd.service.QueryService;
import com.example.esd.service.RequestService;
import com.example.esd.service.SettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Hostel office endpoints (ROLE_ADMIN, enforced in SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final SettingsService settings;
    private final RequestService requests;
    private final ImportService importer;
    private final com.example.esd.service.AuthService auth;
    private final QueryService query;
    private final CurrentUser current;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    @GetMapping("/stats")
    public Stats stats() {
        return query.stats();
    }

    /** Set the end date: after it no requests can be raised or accepted. */
    @PutMapping("/settings")
    public SettingsDto updateSettings(@Valid @RequestBody UpdateSettings body) {
        return settings.update(body, current.get().getRollNo());
    }

    @GetMapping("/requests")
    public List<ChangeRequestDto> requests(@RequestParam(required = false) RequestStatus status) {
        return query.all(status);
    }

    /** Close a pending request (status CLOSED), e.g. leftovers after the end date. */
    @PostMapping("/requests/{id}/reject")
    public ChangeRequestDto reject(@PathVariable UUID id) {
        requests.adminClose(id);
        return query.request(id);
    }

    /** Upload the college allocation sheet ("Rooms for MT2026,Name,Roll Number", optional Email). */
    @PostMapping(value = "/allocations/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResult importCsv(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw ApiException.bad("The uploaded file is empty");
        try (var reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
            return importer.importAllocation(reader);   // random password per new student, returned once
        }
    }

    /** Forgot / never received the emailed password: a new random one, shown once. Signs the student out everywhere. */
    @PostMapping("/students/{rollNo}/reset-password")
    public Credential resetPassword(@PathVariable String rollNo) {
        return auth.resetPassword(rollNo);
    }

    /** Lost the password file? New random passwords for every student who has not signed in yet (returned once). */
    @PostMapping("/students/reset-passwords-not-signed-in")
    public List<Credential> resetPasswordsNotSignedIn() {
        return auth.resetPasswordsOfStudentsNotSignedIn();
    }

    /** Current allocation as CSV. */
    @GetMapping(value = "/allocations/export", produces = "text/csv")
    public ResponseEntity<String> export() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"room-allocation.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(importer.exportAllocation());
    }
}
