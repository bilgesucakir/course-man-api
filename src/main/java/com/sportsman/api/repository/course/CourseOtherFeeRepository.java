package com.sportsman.api.repository.course;

import com.sportsman.api.entity.course.CourseOtherFeeEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseOtherFeeEntity}. */
public interface CourseOtherFeeRepository extends JpaRepository<CourseOtherFeeEntity, UUID> {}
