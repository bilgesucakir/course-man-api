package com.sportsman.api.repository.stats;

import com.sportsman.api.entity.stats.CourseDailyCounterEntity;
import com.sportsman.api.entity.stats.CourseDailyCounterId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseDailyCounterEntity}. */
public interface CourseDailyCounterRepository extends JpaRepository<CourseDailyCounterEntity, CourseDailyCounterId> {}
