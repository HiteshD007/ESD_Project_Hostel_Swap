package com.example.esd.service;

import com.example.esd.dto.Dtos.SettingsDto;
import com.example.esd.dto.Dtos.UpdateSettings;
import com.example.esd.entity.AppSettings;
import com.example.esd.exception.ApiException;
import com.example.esd.repository.AppSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class SettingsService {
    private final AppSettingsRepository repo;
    private final Clock clock;

    @Transactional
    public AppSettings get() {
        return repo.findById(AppSettings.SINGLETON_ID).orElseGet(() -> repo.save(new AppSettings()));
    }

    public Instant now() {
        return clock.instant();
    }

    /** Throws once the end date has passed: no requests can be raised or accepted after it. */
    @Transactional
    public void requireOpen() {
        AppSettings s = get();
        if (!s.isWindowOpen(now())) {
            throw ApiException.forbidden("The room swap window closed on " + s.getRequestDeadline()
                    + ". Contact the hostel office for changes.");
        }
    }

    @Transactional
    public SettingsDto dto() {
        AppSettings s = get();
        return new SettingsDto(s.getRequestDeadline(), s.getAnnouncement(), s.isWindowOpen(now()), now());
    }

    @Transactional
    public SettingsDto update(UpdateSettings body, String adminRollNo) {
        AppSettings s = get();
        s.setRequestDeadline(body.requestDeadline());
        s.setAnnouncement(body.announcement());
        s.setUpdatedAt(now());
        s.setUpdatedBy(adminRollNo);
        return dto();
    }
}
