package com.example.esd.repository;

import com.example.esd.entity.ChangeRequest;
import com.example.esd.entity.Hostel;
import com.example.esd.entity.RequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ChangeRequest r where r.id = :id")
    Optional<ChangeRequest> lockById(@Param("id") UUID id);

    /** Only the requester's id (no entity is loaded, so a later lockById reads the row fresh). */
    @Query("select r.createdBy.id from ChangeRequest r where r.id = :id")
    Optional<UUID> findCreatorId(@Param("id") UUID id);

    List<ChangeRequest> findByCreatedByIdOrderByCreatedAtDesc(UUID userId);

    List<ChangeRequest> findByAcceptedByIdOrderByResolvedAtDesc(UUID userId);

    Optional<ChangeRequest> findFirstByCreatedByIdAndStatus(UUID userId, RequestStatus status);

    /** Pending requests from other students that a student in this room can accept. */
    @Query("""
            select r from ChangeRequest r join fetch r.createdBy
            where r.status = com.example.esd.entity.RequestStatus.PENDING
              and r.createdBy.id <> :userId
              and r.toHostel = :hostel
              and (r.toFloor is null or r.toFloor = :floor)
              and (r.toRoom is null or r.toRoom = :room)
            order by r.createdAt""")
    List<ChangeRequest> findIncoming(@Param("userId") UUID userId, @Param("hostel") Hostel hostel,
                                     @Param("floor") int floor, @Param("room") String room);

}
