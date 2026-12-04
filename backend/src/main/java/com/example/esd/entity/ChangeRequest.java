package com.example.esd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * "Move me to ...": to_hostel only = any room there, + to_floor = any room on that floor, + to_room = that room.
 * When accepted, toFloor/toRoom are set to the room actually received.
 */
@Entity
@Table(name = "room_change_request")
@Getter @Setter @NoArgsConstructor
public class ChangeRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_hostel", nullable = false)
    private Hostel toHostel;

    /** null = any floor */
    @Column(name = "to_floor")
    private Integer toFloor;

    /** null = any room on toFloor */
    @Column(name = "to_room")
    private String toRoom;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_hostel", nullable = false)
    private Hostel fromHostel;

    @Column(name = "from_floor", nullable = false)
    private int fromFloor;

    @Column(name = "from_room", nullable = false)
    private String fromRoom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status = RequestStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accepted_by")
    private User acceptedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    /** Derived from which to_* columns are set. */
    public TargetType targetType() {
        return toRoom != null ? TargetType.ROOM : toFloor != null ? TargetType.FLOOR : TargetType.HOSTEL;
    }

    /** True if a student living in {@code room} can accept this request. */
    public boolean matches(RoomAllocation room) {
        return room != null && room.getHostel() == toHostel
                && (toFloor == null || toFloor == room.getFloor())
                && (toRoom == null || toRoom.equals(room.getRoom()));
    }

    public void resolve(RequestStatus newStatus) {
        this.status = newStatus;
        this.resolvedAt = Instant.now();
    }

    public String targetLabel() {
        return switch (targetType()) {
            case HOSTEL -> "Any room in " + toHostel.displayName;
            case FLOOR -> "Any room on " + toHostel.displayName + " floor " + toFloor;
            case ROOM -> "Room " + RoomAllocation.label(toHostel, toRoom);
        };
    }
}
