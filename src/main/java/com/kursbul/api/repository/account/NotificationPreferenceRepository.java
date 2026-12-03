package com.kursbul.api.repository.account;

import com.kursbul.api.entity.account.NotificationPreferenceEntity;
import com.kursbul.api.entity.account.NotificationPreferenceId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link NotificationPreferenceEntity}. */
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreferenceEntity, NotificationPreferenceId> {

    @Query("select p from NotificationPreferenceEntity p where p.id.accountId = :accountId")
    List<NotificationPreferenceEntity> findOfAccount(@Param("accountId") UUID accountId);
}
