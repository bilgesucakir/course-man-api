package com.kursbul.api.repository.stats;

import com.kursbul.api.entity.stats.ExportJobEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ExportJobEntity}. */
public interface ExportJobRepository extends JpaRepository<ExportJobEntity, UUID> {}
