package com.example.esd.service;

import com.example.esd.dto.Dtos.CreateRequest;
import com.example.esd.entity.*;
import com.example.esd.exception.ApiException;
import com.example.esd.repository.ChangeRequestRepository;
import com.example.esd.repository.RoomAllocationRepository;
import com.example.esd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.example.esd.entity.RequestStatus.*;

/**
 * Request lifecycle: PENDING -> ACCEPTED (rooms swapped) | REJECTED | CANCELLED | CLOSED.
 * After the college's end date nothing can be raised or accepted.
 * A student has one pending request at a time; once it is resolved they can raise the next one.
 */
@Service
@RequiredArgsConstructor
public class RequestService {
    private final ChangeRequestRepository requests;
    private final RoomAllocationRepository allocations;
    private final UserRepository users;
    private final SettingsService settings;

    @Transactional
    public ChangeRequest create(User me, CreateRequest body) {
        settings.requireOpen();
        if (me.getRole() != Role.STUDENT) throw ApiException.forbidden("Only students can raise requests");
        RoomAllocation mine = allocations.findByUserId(me.getId())
                .orElseThrow(() -> ApiException.bad("You have no room allocated yet"));
        requests.findFirstByCreatedByIdAndStatus(me.getId(), PENDING).ifPresent(r -> {
            throw ApiException.conflict("You already have an open request (" + r.targetLabel()
                    + "). Cancel it or wait for it to be answered before raising another.");
        });

        ChangeRequest r = new ChangeRequest();
        r.setCreatedBy(me);
        r.setFromHostel(mine.getHostel());
        r.setFromFloor(mine.getFloor());
        r.setFromRoom(mine.getRoom());

        if (body.targetRollNo() != null && !body.targetRollNo().isBlank()) {
            User other = users.findByRollNoIgnoreCase(body.targetRollNo().trim())
                    .orElseThrow(() -> ApiException.notFound("Student " + body.targetRollNo()));
            setTarget(r, allocations.findByUserId(other.getId())
                    .orElseThrow(() -> ApiException.bad(other.getRollNo() + " has no room allocated")));
        } else {
            if (body.toHostel() == null) throw ApiException.bad("Choose toHostel, or targetRollNo");
            r.setToHostel(body.toHostel());
            String room = body.toRoom() == null || body.toRoom().isBlank() ? null : body.toRoom().trim();
            if (room != null) {
                if (body.toFloor() == null) throw ApiException.bad("Choose a floor before choosing a room");
                String number = RoomCode.parse(room).map(RoomCode::room).orElse(room.toUpperCase()); // "521A" or "B521A"
                RoomAllocation target = allocations.findByHostelAndRoom(body.toHostel(), number)
                        .filter(a -> a.getFloor() == body.toFloor())
                        .orElseThrow(() -> ApiException.notFound("Occupied room " + RoomAllocation.label(body.toHostel(), number)
                                + " on floor " + body.toFloor()));
                setTarget(r, target);
            } else if (body.toFloor() != null) {
                if (!allocations.existsByHostelAndFloor(body.toHostel(), body.toFloor())) {
                    throw ApiException.notFound(body.toHostel().displayName + " floor " + body.toFloor());
                }
                r.setToFloor(body.toFloor());
            }
        }
        if (r.matches(mine)) throw ApiException.bad("You are already in " + r.targetLabel().replace("Any room ", ""));
        return requests.save(r);
    }

    private static void setTarget(ChangeRequest r, RoomAllocation room) {
        r.setToHostel(room.getHostel());
        r.setToFloor(room.getFloor());
        r.setToRoom(room.getRoom());
    }

    /** A matching student accepts: the two rooms swap immediately. */
    @Transactional
    public ChangeRequest accept(User me, UUID requestId) {
        ChangeRequest r = pending(requestId);
        settings.requireOpen();
        Map<UUID, RoomAllocation> rooms = allocations.lockByUserIds(List.of(r.getCreatedBy().getId(), me.getId())).stream()
                .collect(Collectors.toMap(x -> x.getUser().getId(), Function.identity()));
        RoomAllocation theirs = rooms.get(r.getCreatedBy().getId()), mine = rooms.get(me.getId());
        if (r.getCreatedBy().getId().equals(me.getId())) throw ApiException.bad("You cannot accept your own request");
        if (!r.matches(mine)) throw ApiException.forbidden("Your room does not match this request");
        if (theirs == null) throw ApiException.conflict("The requester no longer has a room");

        // swap; uq_hostel_room is checked at commit, so both rows can change in one go
        Hostel h1 = theirs.getHostel(), h2 = mine.getHostel();
        int f1 = theirs.getFloor(), f2 = mine.getFloor();
        String n1 = theirs.getRoom(), n2 = mine.getRoom();
        mine.setHostel(h1); mine.setFloor(f1); mine.setRoom(n1);
        theirs.setHostel(h2); theirs.setFloor(f2); theirs.setRoom(n2);
        allocations.flush();

        // record the room actually received
        r.setToHostel(h2);
        r.setToFloor(f2);
        r.setToRoom(n2);
        r.setAcceptedBy(me);
        r.resolve(ACCEPTED);

        // my own pending request was written for my old room: close it, I can raise a new one
        requests.findFirstByCreatedByIdAndStatus(me.getId(), PENDING).ifPresent(own -> own.resolve(CLOSED));
        return r;
    }

    /** Only the occupant of a specifically requested room can reject; broader requests stay for others. */
    @Transactional
    public ChangeRequest reject(User me, UUID requestId) {
        ChangeRequest r = pending(requestId);
        if (r.targetType() != TargetType.ROOM || !r.matches(allocations.findByUserId(me.getId()).orElse(null))) {
            throw ApiException.forbidden("Only the occupant of the requested room can reject it");
        }
        r.setAcceptedBy(me);
        r.resolve(REJECTED);
        return r;
    }

    @Transactional
    public ChangeRequest cancel(User me, UUID requestId) {
        ChangeRequest r = pending(requestId);
        if (!r.getCreatedBy().getId().equals(me.getId())) throw ApiException.forbidden("Only the requester can cancel");
        r.resolve(CANCELLED);
        return r;
    }

    /** The college closes a leftover request (e.g. after the end date). */
    @Transactional
    public ChangeRequest adminClose(UUID requestId) {
        ChangeRequest r = pending(requestId);
        r.resolve(CLOSED);
        return r;
    }

    private ChangeRequest pending(UUID id) {
        ChangeRequest r = requests.lockById(id).orElseThrow(() -> ApiException.notFound("Request"));
        if (r.getStatus() != PENDING) throw ApiException.conflict("This request is already " + r.getStatus());
        return r;
    }
}
