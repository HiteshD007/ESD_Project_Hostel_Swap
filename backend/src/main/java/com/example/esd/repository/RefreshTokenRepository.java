package com.example.esd.repository;

import com.example.esd.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    /** Locked, so two refreshes with the same token cannot both succeed. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RefreshToken t join fetch t.user where t.tokenHash = :hash")
    Optional<RefreshToken> lockByHash(@Param("hash") String hash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshToken t set t.revokedAt = :now where t.user.id = :userId and t.revokedAt is null")
    int revokeAllForUser(@Param("userId") UUID userId, @Param("now") Instant now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshToken t set t.revokedAt = :now where t.user.id in :userIds and t.revokedAt is null")
    int revokeAllForUsers(@Param("userIds") java.util.Collection<UUID> userIds, @Param("now") Instant now);

    /** Housekeeping: drop this user's tokens that can no longer be used. */
    @Modifying
    @Query("delete from RefreshToken t where t.user.id = :userId and (t.expiresAt < :now or t.revokedAt is not null)")
    int deleteDeadForUser(@Param("userId") UUID userId, @Param("now") Instant now);
}
