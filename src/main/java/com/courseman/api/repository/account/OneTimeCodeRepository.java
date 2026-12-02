package com.courseman.api.repository.account;

import com.courseman.api.entity.account.OneTimeCodeEntity;
import com.courseman.api.entity.account.enums.OneTimeCodePurpose;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link OneTimeCodeEntity}. */
public interface OneTimeCodeRepository extends JpaRepository<OneTimeCodeEntity, UUID> {

    /** The newest code of this purpose that is not used or killed yet. Row lock, so a code can be used only once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OneTimeCodeEntity> findFirstByAccount_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
            UUID accountId, OneTimeCodePurpose purpose);

    /** The newest code of this purpose, used or not. Used for the resend cooldown. */
    Optional<OneTimeCodeEntity> findFirstByAccount_IdAndPurposeOrderByCreatedAtDesc(UUID accountId, OneTimeCodePurpose purpose);

    /** Kills older unused codes of the same purpose (they get used_at, so they can never be accepted). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update OneTimeCodeEntity c set c.usedAt = :now where c.account.id = :accountId and c.purpose = :purpose and c.usedAt is null")
    int killUnused(@Param("accountId") UUID accountId, @Param("purpose") OneTimeCodePurpose purpose, @Param("now") Instant now);
}
