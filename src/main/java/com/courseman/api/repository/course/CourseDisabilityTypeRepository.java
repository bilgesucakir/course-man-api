package com.courseman.api.repository.course;

import com.courseman.api.entity.course.CourseDisabilityTypeEntity;
import com.courseman.api.entity.course.CourseDisabilityTypeId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link CourseDisabilityTypeEntity}. */
public interface CourseDisabilityTypeRepository extends JpaRepository<CourseDisabilityTypeEntity, CourseDisabilityTypeId> {

    @Query("select t from CourseDisabilityTypeEntity t where t.id.courseId = :courseId")
    List<CourseDisabilityTypeEntity> findByCourseId(@Param("courseId") UUID courseId);
}
