package com.example.esd.dto;

import com.example.esd.entity.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** All request/response bodies of the REST API. */
public final class Dtos {
    private Dtos() {}

    // ---- auth ----
    /** role (optional): which login the user picked, STUDENT or ADMIN; the account must have that role. */
    public record LoginRequest(@NotBlank String username, @NotBlank String password, Role role) {}
    /** accessToken: JWT for the Authorization header. refreshToken: send to /api/auth/refresh when it expires. */
    public record LoginResponse(String accessToken, String refreshToken, String tokenType, long expiresIn, UserDto user) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}
    public record AuthProviders(boolean password, boolean microsoft, String microsoftLoginUrl, String emailDomain) {}
    public record ChangePasswordRequest(String currentPassword, @NotBlank @Size(min = 8, max = 100) String newPassword) {}

    // ---- people & rooms ----
    /** hostel is LILAVATI / BHASKARA; label is e.g. "L-204". */
    public record RoomDto(Hostel hostel, String hostelName, int floor, String room, String label) {}
    public record UserDto(UUID id, String rollNo, String name, String email, boolean emailVerified, Role role, RoomDto room,
                          boolean mustChangePassword) {}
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

    // ---- settings ----
    public record SettingsDto(Instant requestDeadline, String announcement,
                              boolean windowOpen, Instant serverTime) {}
    public record UpdateSettings(Instant requestDeadline, @Size(max = 500) String announcement) {}

    // ---- dashboard / admin ----
    public record Dashboard(UserDto me, SettingsDto settings, int incoming, ChangeRequestDto openRequest) {}
    /** credentials: the random password of each NEW student. Returned once, never stored in plain text. */
    public record ImportResult(int rows, int created, int updated, int moved, List<String> errors, List<Credential> credentials) {}

    /** One student's login, for emailing. */
    public record Credential(String room, String name, String rollNo, String email, String password) {}
    /** notSignedIn: students still on a generated password. */
    public record Stats(long students, long allocated, long pending, long accepted, long notSignedIn, SettingsDto settings) {}
}
