package com.kursbul.api.repository.notification;

import com.kursbul.api.entity.notification.NotificationEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link NotificationEntity}. Every lookup is scoped by the account of the path. */
public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {

    Page<NotificationEntity> findByAccount_Id(UUID accountId, Pageable pageable);

    Page<NotificationEntity> findByAccount_IdAndReadAtIsNull(UUID accountId, Pageable pageable);

    long countByAccount_IdAndReadAtIsNull(UUID accountId);

    Optional<NotificationEntity> findByIdAndAccount_Id(UUID id, UUID accountId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update NotificationEntity n set n.readAt = :now where n.account.id = :accountId and n.readAt is null")
    int markAllRead(@Param("accountId") UUID accountId, @Param("now") Instant now);
}
