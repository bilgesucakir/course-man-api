package com.sportsman.api.repository.stats;

import com.sportsman.api.entity.stats.SearchLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link SearchLogEntity}. */
public interface SearchLogRepository extends JpaRepository<SearchLogEntity, Long> {}
