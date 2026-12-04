package com.example.esd.controller;

import com.example.esd.dto.Dtos.*;
import com.example.esd.security.CurrentUser;
import com.example.esd.service.QueryService;
import com.example.esd.service.RequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RequestController {
    private final RequestService requests;
    private final QueryService query;
    private final CurrentUser current;

    /** Raise a request: cross block (HOSTEL), FLOOR, ROOM, or a specific student via targetRollNo. One open request at a time. */
    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public ChangeRequestDto create(@Valid @RequestBody CreateRequest body) {
        return query.request(requests.create(current.get(), body).getId());
    }

    /** All my requests, newest first. */
    @GetMapping("/requests/mine")
    public List<ChangeRequestDto> mine() {
        return query.mine(current.get());
    }

    /** Pending requests from others that my room matches: I can accept (or reject, if it names my room). */
    @GetMapping("/requests/incoming")
    public List<ChangeRequestDto> incoming() {
        return query.incoming(current.get());
    }

    /** Requests I accepted or rejected. */
    @GetMapping("/requests/responded")
    public List<ChangeRequestDto> responded() {
        return query.responded(current.get());
    }

    @GetMapping("/requests/{id}")
    public ChangeRequestDto get(@PathVariable UUID id) {
        return query.requestFor(current.get(), id);
    }

    @PostMapping("/requests/{id}/accept")
    public ChangeRequestDto accept(@PathVariable UUID id) {
        requests.accept(current.get(), id);
        return query.request(id);
    }

    @PostMapping("/requests/{id}/reject")
    public ChangeRequestDto reject(@PathVariable UUID id) {
        requests.reject(current.get(), id);
        return query.request(id);
    }

    @PostMapping("/requests/{id}/cancel")
    public ChangeRequestDto cancel(@PathVariable UUID id) {
        requests.cancel(current.get(), id);
        return query.request(id);
    }

    /** My completed room swaps (either side). */
    @GetMapping("/history/me")
    public List<ChangeRequestDto> history() {
        return query.history(current.get());
    }
}
