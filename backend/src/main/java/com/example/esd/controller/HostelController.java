package com.example.esd.controller;

import com.example.esd.dto.Dtos.*;
import com.example.esd.entity.Hostel;
import com.example.esd.service.QueryService;
import com.example.esd.service.SettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HostelController {
    private final QueryService query;
    private final SettingsService settings;

    /** Lilavati and Bhaskara with their floors. */
    @GetMapping("/hostels")
    public List<HostelDto> hostels() {
        return query.hostels();
    }

    /** Rooms on one floor and who lives in each. */
    @GetMapping("/hostels/{hostel}/floors/{floor}")
    public List<RoomOccupant> floor(@PathVariable Hostel hostel, @PathVariable int floor) {
        return query.floor(hostel, floor);
    }

    /** Public: deadline set by the college and whether the swap window is open. */
    @GetMapping("/settings")
    public SettingsDto settings() {
        return settings.dto();
    }
}
