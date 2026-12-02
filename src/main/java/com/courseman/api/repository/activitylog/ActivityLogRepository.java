package com.courseman.api.repository.activitylog;

import com.courseman.api.entity.activitylog.ActivityLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ActivityLogEntity}. */
public interface ActivityLogRepository extends JpaRepository<ActivityLogEntity, Long> {}
