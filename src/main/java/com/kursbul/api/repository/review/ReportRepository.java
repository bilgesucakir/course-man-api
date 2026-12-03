package com.kursbul.api.repository.review;

import com.kursbul.api.entity.review.ReportEntity;
import com.kursbul.api.entity.review.enums.ReportStatus;
import com.kursbul.api.entity.review.enums.ReportTargetType;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ReportEntity}. The reporter sees only their own reports. */
public interface ReportRepository extends JpaRepository<ReportEntity, UUID> {

    Page<ReportEntity> findByReporterAccount_Id(UUID accountId, Pageable pageable);

    boolean existsByReporterAccount_IdAndTargetTypeAndTargetIdAndStatus(UUID accountId, ReportTargetType targetType, UUID targetId, ReportStatus status);
}
