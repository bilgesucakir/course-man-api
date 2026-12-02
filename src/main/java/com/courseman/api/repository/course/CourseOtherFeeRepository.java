package com.courseman.api.repository.course;

import com.courseman.api.entity.course.CourseOtherFeeEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseOtherFeeEntity}. */
public interface CourseOtherFeeRepository extends JpaRepository<CourseOtherFeeEntity, UUID> {}
