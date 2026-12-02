package com.courseman.api.repository.course;

import com.courseman.api.entity.course.CourseDisabilityTypeEntity;
import com.courseman.api.entity.course.CourseDisabilityTypeId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseDisabilityTypeEntity}. */
public interface CourseDisabilityTypeRepository extends JpaRepository<CourseDisabilityTypeEntity, CourseDisabilityTypeId> {}
