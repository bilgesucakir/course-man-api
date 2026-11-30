package com.sportsman.api.repository.activitylog;

import com.sportsman.api.entity.activitylog.ActivityLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ActivityLogEntity}. */
public interface ActivityLogRepository extends JpaRepository<ActivityLogEntity, Long> {}
