package com.kursbul.api.repository.stats;

import com.kursbul.api.entity.stats.CourseDailyCounterEntity;
import com.kursbul.api.entity.stats.CourseDailyCounterId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseDailyCounterEntity}. */
public interface CourseDailyCounterRepository extends JpaRepository<CourseDailyCounterEntity, CourseDailyCounterId> {}
