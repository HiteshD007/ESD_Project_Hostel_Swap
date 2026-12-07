package com.example.esd;

import com.example.esd.dto.Dtos.CreateRequest;
import com.example.esd.entity.Hostel;
import com.example.esd.entity.RequestStatus;
import com.example.esd.entity.RoomAllocation;
import com.example.esd.entity.User;
import com.example.esd.exception.ApiException;
import com.example.esd.repository.ChangeRequestRepository;
import com.example.esd.repository.RoomAllocationRepository;
import com.example.esd.repository.UserRepository;
import com.example.esd.service.RequestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real concurrent transactions (no test transaction around them), on a database of its own:
 * the extra property gives this class its own Spring context and throwaway MySQL database.
 */
@SpringBootTest(properties = "app.jwt.access-token-minutes=16")
@Import(MySqlTestDatabaseConfig.class)
class ConcurrentAcceptTests {
    @Autowired RequestService requests;
    @Autowired ChangeRequestRepository requestRows;
    @Autowired RoomAllocationRepository allocations;
    @Autowired UserRepository users;

    /** A accepts B's request while B accepts A's: one swap happens, the other gets a clean 409, no deadlock. */
    @Test
    void crossingAcceptsSwapOnceWithoutDeadlock() throws Exception {
        List<RoomAllocation> all = allocations.findAllWithUser();
        RoomAllocation ra = all.stream().filter(x -> x.getHostel() == Hostel.LILAVATI).findFirst().orElseThrow();
        RoomAllocation rb = all.stream().filter(x -> x.getHostel() == Hostel.BHASKARA).findFirst().orElseThrow();
        User a = users.findById(ra.getUser().getId()).orElseThrow(), b = users.findById(rb.getUser().getId()).orElseThrow();
        String roomA = ra.label(), roomB = rb.label();

        UUID aWantsB = requests.create(a, new CreateRequest(null, null, null, b.getRollNo())).getId();
        UUID bWantsA = requests.create(b, new CreateRequest(null, null, null, a.getRollNo())).getId();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        List<Future<String>> results = new ArrayList<>();
        results.add(pool.submit(() -> { start.await(); return attempt(() -> requests.accept(b, aWantsB)); }));
        results.add(pool.submit(() -> { start.await(); return attempt(() -> requests.accept(a, bWantsA)); }));
        List<String> outcomes = new ArrayList<>();
        for (Future<String> f : results) outcomes.add(f.get(30, TimeUnit.SECONDS));
        pool.shutdown();

        assertThat(outcomes).containsExactlyInAnyOrder("ok", "409");
        // the rooms swapped exactly once
        assertThat(allocations.findByUserId(a.getId()).orElseThrow().label()).isEqualTo(roomB);
        assertThat(allocations.findByUserId(b.getId()).orElseThrow().label()).isEqualTo(roomA);
        // one request ACCEPTED, the other CLOSED (its requester's room changed)
        assertThat(List.of(requestRows.findById(aWantsB).orElseThrow().getStatus(), requestRows.findById(bWantsA).orElseThrow().getStatus()))
                .containsExactlyInAnyOrder(RequestStatus.ACCEPTED, RequestStatus.CLOSED);
    }

    private static String attempt(Runnable action) {
        try {
            action.run();
            return "ok";
        } catch (ApiException e) {
            return String.valueOf(e.getStatus().value());
        } catch (RuntimeException e) {
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }
}
