package com.example.esd.dto;

import com.example.esd.entity.*;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** All request/response bodies of the REST API. */
public final class Dtos {
    private Dtos() {}

    // ---- auth ----
    /** username: roll number or email. */
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    /** accessToken: JWT for the Authorization header. refreshToken: send to /api/auth/refresh when it expires. */
    public record LoginResponse(String accessToken, String refreshToken, String tokenType, long expiresIn, UserDto user) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}
    public record AuthProviders(boolean password, boolean google, String googleLoginUrl) {}

    // ---- people & rooms ----
    /** hostel is LILAVATI / BHASKARA; label is e.g. "L-204". */
    public record RoomDto(Hostel hostel, String hostelName, int floor, String room, String label) {}
    public record UserDto(UUID id, String rollNo, String name, String email, RoomDto room) {}
    public record StudentBrief(String rollNo, String name) {}
    public record RoomOccupant(String room, String label, StudentBrief student) {}
    public record FloorSummary(int floor, int rooms) {}
    public record HostelDto(Hostel hostel, String name, String code, int rooms, List<FloorSummary> floors) {}

    // ---- requests ----
    /**
     * toHostel (+ toFloor, + toRoom which needs toFloor), or targetRollNo to ask for one student's room.
     * toRoom accepts "521A" or the full code "B521A".
     */
    public record CreateRequest(Hostel toHostel, Integer toFloor, String toRoom, String targetRollNo) {}

    /** receivedRoom is set once accepted. */
    public record ChangeRequestDto(UUID id, StudentBrief createdBy, TargetType targetType, String targetLabel,
                                   Hostel toHostel, Integer toFloor, String toRoom, StudentBrief targetOccupant,
                                   RequestStatus status, RoomDto fromRoom, RoomDto requesterCurrentRoom,
                                   StudentBrief acceptedBy, RoomDto receivedRoom, Instant createdAt, Instant resolvedAt) {}

    // ---- dashboard ----
    public record Dashboard(UserDto me, int incoming, ChangeRequestDto openRequest) {}
}
