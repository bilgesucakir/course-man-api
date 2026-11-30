package com.sportsman.api.repository.notification;

import com.sportsman.api.entity.notification.NotificationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link NotificationEntity}. */
public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {}
