package com.sportsman.api.repository.account;

import com.sportsman.api.entity.account.NotificationPreferenceEntity;
import com.sportsman.api.entity.account.NotificationPreferenceId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link NotificationPreferenceEntity}. */
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreferenceEntity, NotificationPreferenceId> {}
