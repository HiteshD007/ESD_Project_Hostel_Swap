package com.example.esd.repository;

import com.example.esd.entity.Hostel;
import com.example.esd.entity.RoomAllocation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoomAllocationRepository extends JpaRepository<RoomAllocation, UUID> {
    Optional<RoomAllocation> findByUserId(UUID userId);

    Optional<RoomAllocation> findByHostelAndRoom(Hostel hostel, String room);

    boolean existsByHostelAndFloor(Hostel hostel, int floor);

    @Query("select a from RoomAllocation a join fetch a.user where a.hostel = :hostel and a.floor = :floor order by a.room")
    List<RoomAllocation> findOnFloor(@Param("hostel") Hostel hostel, @Param("floor") int floor);

    @Query("select a from RoomAllocation a join fetch a.user order by a.hostel, a.floor, a.room")
    List<RoomAllocation> findAllWithUser();

    /** Locks the rows (in id order, so two concurrent swaps cannot deadlock). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from RoomAllocation a where a.user.id in :userIds order by a.id")
    List<RoomAllocation> lockByUserIds(@Param("userIds") Collection<UUID> userIds);
}
