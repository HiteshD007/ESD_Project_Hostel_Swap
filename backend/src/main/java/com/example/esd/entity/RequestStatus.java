package com.example.esd.entity;

public enum RequestStatus {
    /** Waiting for a matching student to accept. */
    PENDING,
    /** Rooms swapped. */
    ACCEPTED,
    /** Rejected by the room's occupant, or closed by the college. */
    REJECTED,
    /** Withdrawn by the requester. */
    CANCELLED,
    /** Closed automatically because the requester's room changed another way. */
    CLOSED;
}
