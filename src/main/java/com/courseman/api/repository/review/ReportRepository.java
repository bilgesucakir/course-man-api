package com.courseman.api.repository.review;

import com.courseman.api.entity.review.ReportEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ReportEntity}. */
public interface ReportRepository extends JpaRepository<ReportEntity, UUID> {}
