package com.courseman.api.repository.stats;

import com.courseman.api.entity.stats.ExportJobEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ExportJobEntity}. */
public interface ExportJobRepository extends JpaRepository<ExportJobEntity, UUID> {}
