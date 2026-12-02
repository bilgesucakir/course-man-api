package com.kursbul.api.repository.stats;

import com.kursbul.api.entity.stats.DemandDailyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link DemandDailyEntity}. */
public interface DemandDailyRepository extends JpaRepository<DemandDailyEntity, Long> {}
