package com.kursbul.api.repository.review;

import com.kursbul.api.entity.review.ReportEntity;
import com.kursbul.api.entity.review.enums.ReportStatus;
import com.kursbul.api.entity.review.enums.ReportTargetType;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ReportEntity}. The reporter sees only their own reports. */
public interface ReportRepository extends JpaRepository<ReportEntity, UUID>, JpaSpecificationExecutor<ReportEntity> {

    /** The report with a row lock: two admins closing it at once are handled one after the other (the second gets 409). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReportEntity r where r.id = :id")
    Optional<ReportEntity> findByIdForUpdate(@Param("id") UUID id);


    Page<ReportEntity> findByReporterAccount_Id(UUID accountId, Pageable pageable);

    boolean existsByReporterAccount_IdAndTargetTypeAndTargetIdAndStatus(UUID accountId, ReportTargetType targetType, UUID targetId, ReportStatus status);
}
