package com.courseman.api.repository.course;

import com.courseman.api.entity.course.CourseEntity;
import com.courseman.api.entity.course.enums.CourseStatus;
import com.courseman.api.entity.course.enums.LocationMode;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link CourseEntity}. */
public interface CourseRepository extends JpaRepository<CourseEntity, UUID>, JpaSpecificationExecutor<CourseEntity> {

    /** A course is always looked up together with the provider of the path, so another provider's course is a 404. */
    Optional<CourseEntity> findByIdAndProvider_Id(UUID id, UUID providerId);

    /** Does a course that is not in this status use the location? (Location deletion: archived courses do not count.) */
    boolean existsByLocation_IdAndStatusNot(UUID locationId, CourseStatus status);

    /** Detaches archived courses from a location that is being deleted: they become "to be agreed". */
    @Modifying(flushAutomatically = true)
    @Query("update versioned CourseEntity c set c.location = null, c.locationMode = :mode where c.location.id = :locationId")
    int detachLocation(@Param("locationId") UUID locationId, @Param("mode") LocationMode mode);
}
