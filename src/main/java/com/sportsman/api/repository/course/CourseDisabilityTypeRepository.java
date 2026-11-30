package com.sportsman.api.repository.course;

import com.sportsman.api.entity.course.CourseDisabilityTypeEntity;
import com.sportsman.api.entity.course.CourseDisabilityTypeId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseDisabilityTypeEntity}. */
public interface CourseDisabilityTypeRepository extends JpaRepository<CourseDisabilityTypeEntity, CourseDisabilityTypeId> {}
