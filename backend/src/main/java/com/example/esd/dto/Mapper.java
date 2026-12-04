package com.example.esd.dto;

import com.example.esd.dto.Dtos.*;
import com.example.esd.entity.*;
import com.example.esd.repository.RoomAllocationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Entity to DTO mapping. Call inside a transaction so lazy relations can load. */
@Component
@RequiredArgsConstructor
public class Mapper {
    private final RoomAllocationRepository allocations;

    public static RoomDto room(Hostel hostel, Integer floor, String room) {
        if (hostel == null || room == null) return null;
        return new RoomDto(hostel, hostel.displayName, floor == null ? 0 : floor, room, RoomAllocation.label(hostel, room));
    }

    public static RoomDto room(RoomAllocation a) {
        return a == null ? null : room(a.getHostel(), a.getFloor(), a.getRoom());
    }

    public static StudentBrief brief(User u) {
        return u == null ? null : new StudentBrief(u.getRollNo(), u.getName());
    }

    public RoomDto roomOf(User u) {
        return u == null ? null : allocations.findByUserId(u.getId()).map(Mapper::room).orElse(null);
    }

    public UserDto user(User u) {
        return new UserDto(u.getId(), u.getRollNo(), u.getName(), u.getEmail(), u.isEmailVerified(), u.getRole(), roomOf(u),
                u.isMustChangePassword());
    }

    public ChangeRequestDto request(ChangeRequest r) {
        boolean pending = r.getStatus() == RequestStatus.PENDING, accepted = r.getStatus() == RequestStatus.ACCEPTED;
        StudentBrief occupant = pending && r.getToRoom() != null
                ? allocations.findByHostelAndRoom(r.getToHostel(), r.getToRoom()).map(a -> brief(a.getUser())).orElse(null)
                : null;
        return new ChangeRequestDto(r.getId(), brief(r.getCreatedBy()), r.targetType(), r.targetLabel(),
                r.getToHostel(), r.getToFloor(), r.getToRoom(), occupant, r.getStatus(),
                room(r.getFromHostel(), r.getFromFloor(), r.getFromRoom()), roomOf(r.getCreatedBy()),
                brief(r.getAcceptedBy()), accepted ? room(r.getToHostel(), r.getToFloor(), r.getToRoom()) : null,
                r.getCreatedAt(), r.getResolvedAt());
    }
}
