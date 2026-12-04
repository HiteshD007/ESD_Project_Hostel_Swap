package com.example.esd.service;

import com.example.esd.dto.Dtos.*;
import com.example.esd.dto.Mapper;
import com.example.esd.entity.*;
import com.example.esd.exception.ApiException;
import com.example.esd.repository.ChangeRequestRepository;
import com.example.esd.repository.RoomAllocationRepository;
import com.example.esd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/** Read-only views; mapped to DTOs inside the transaction. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QueryService {
    private final ChangeRequestRepository requests;
    private final RoomAllocationRepository allocations;
    private final UserRepository users;
    private final SettingsService settings;
    private final Mapper mapper;

    public UserDto me(User u) {
        return mapper.user(u);
    }

    public Dashboard dashboard(User u) {
        ChangeRequestDto open = requests.findFirstByCreatedByIdAndStatus(u.getId(), RequestStatus.PENDING).map(mapper::request).orElse(null);
        return new Dashboard(mapper.user(u), settings.dto(), incomingEntities(u).size(), open);
    }

    public ChangeRequestDto request(UUID id) {
        return mapper.request(requests.findById(id).orElseThrow(() -> ApiException.notFound("Request")));
    }

    public ChangeRequestDto requestFor(User me, UUID id) {
        ChangeRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound("Request"));
        boolean visible = me.getRole() == Role.ADMIN || r.getCreatedBy().getId().equals(me.getId())
                || (r.getAcceptedBy() != null && r.getAcceptedBy().getId().equals(me.getId()))
                || (r.getStatus() == RequestStatus.PENDING && r.matches(allocations.findByUserId(me.getId()).orElse(null)));
        if (!visible) throw ApiException.forbidden("You cannot see this request");
        return mapper.request(r);
    }

    public List<ChangeRequestDto> mine(User me) {
        return requests.findByCreatedByIdOrderByCreatedAtDesc(me.getId()).stream().map(mapper::request).toList();
    }

    public List<ChangeRequestDto> incoming(User me) {
        return incomingEntities(me).stream().map(mapper::request).toList();
    }

    public List<ChangeRequestDto> responded(User me) {
        return requests.findByAcceptedByIdOrderByResolvedAtDesc(me.getId()).stream().map(mapper::request).toList();
    }

    public List<ChangeRequestDto> history(User me) {
        return requests.findHistory(me.getId()).stream().map(mapper::request).toList();
    }

    public List<ChangeRequestDto> all(RequestStatus status) {
        return (status == null ? requests.findAllByOrderByCreatedAtDesc() : requests.findByStatusOrderByCreatedAtAsc(status))
                .stream().map(mapper::request).toList();
    }

    /** Hostels and floors, built from the allocation table. */
    public List<HostelDto> hostels() {
        Map<Hostel, List<RoomAllocation>> byHostel = allocations.findAll().stream()
                .collect(Collectors.groupingBy(RoomAllocation::getHostel));
        List<HostelDto> out = new ArrayList<>();
        for (Hostel h : Hostel.values()) {
            List<RoomAllocation> rooms = byHostel.getOrDefault(h, List.of());
            List<FloorSummary> floors = rooms.stream().collect(Collectors.groupingBy(RoomAllocation::getFloor, TreeMap::new, Collectors.counting()))
                    .entrySet().stream().map(e -> new FloorSummary(e.getKey(), e.getValue().intValue())).toList();
            out.add(new HostelDto(h, h.displayName, h.code, rooms.size(), floors));
        }
        return out;
    }

    public List<RoomOccupant> floor(Hostel hostel, int floor) {
        return allocations.findOnFloor(hostel, floor).stream()
                .map(a -> new RoomOccupant(a.getRoom(), a.label(), Mapper.brief(a.getUser()))).toList();
    }

    public Stats stats() {
        return new Stats(users.countByRole(Role.STUDENT), allocations.count(),
                requests.countByStatus(RequestStatus.PENDING),
                requests.countByStatus(RequestStatus.ACCEPTED), users.countByRoleAndMustChangePasswordTrue(Role.STUDENT),
                settings.dto());
    }

    private List<ChangeRequest> incomingEntities(User me) {
        return allocations.findByUserId(me.getId())
                .map(a -> requests.findIncoming(me.getId(), a.getHostel(), a.getFloor(), a.getRoom()))
                .orElse(List.of());
    }
}
