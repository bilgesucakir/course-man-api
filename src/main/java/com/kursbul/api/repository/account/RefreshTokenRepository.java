package com.kursbul.api.repository.account;

import com.kursbul.api.entity.account.RefreshTokenEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link RefreshTokenEntity}. */
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {

    /** Row lock: two requests presenting the same token are handled one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshTokenEntity t set t.revokedAt = :now where t.familyId = :familyId and t.revokedAt is null")
    int revokeFamily(@Param("familyId") UUID familyId, @Param("now") Instant now);

    /** Active = the family's newest token is neither used, revoked nor expired. Scoped by the account, so another account's family counts 0. */
    @Query("select count(t) from RefreshTokenEntity t where t.account.id = :accountId and t.familyId = :familyId "
            + "and t.usedAt is null and t.revokedAt is null and t.expiresAt > :now")
    long countActiveInFamily(@Param("accountId") UUID accountId, @Param("familyId") UUID familyId, @Param("now") Instant now);

    /** Revokes one session of the account (the family id alone is never enough). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshTokenEntity t set t.revokedAt = :now where t.account.id = :accountId and t.familyId = :familyId and t.revokedAt is null")
    int revokeFamilyOfAccount(@Param("accountId") UUID accountId, @Param("familyId") UUID familyId, @Param("now") Instant now);

    /** Revokes every session of the account except one (the current one, after an email change). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshTokenEntity t set t.revokedAt = :now where t.account.id = :accountId and t.familyId <> :keepFamilyId and t.revokedAt is null")
    int revokeAllExceptFamily(@Param("accountId") UUID accountId, @Param("keepFamilyId") UUID keepFamilyId, @Param("now") Instant now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshTokenEntity t set t.revokedAt = :now where t.account.id = :accountId and t.revokedAt is null")
    int revokeAllForAccount(@Param("accountId") UUID accountId, @Param("now") Instant now);
}
