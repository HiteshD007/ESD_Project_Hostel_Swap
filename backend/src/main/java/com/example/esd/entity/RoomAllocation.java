package com.example.esd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** The current room of one student. */
@Entity
@Table(name = "hostel_room_allocation")
@Getter @Setter @NoArgsConstructor
public class RoomAllocation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Hostel hostel;

    @Column(nullable = false)
    private int floor;

    /** e.g. "521A" */
    @Column(nullable = false)
    private String room;

    public RoomAllocation(User user, Hostel hostel, int floor, String room) {
        this.user = user;
        this.hostel = hostel;
        this.floor = floor;
        this.room = room;
    }

    public String label() {
        return label(hostel, room);
    }

    /** Same format as the college sheet: B521A. */
    public static String label(Hostel hostel, String room) {
        return hostel == null || room == null ? null : hostel.code + room;
    }
}
