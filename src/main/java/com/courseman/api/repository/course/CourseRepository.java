package com.courseman.api.repository.course;

import com.courseman.api.entity.course.CourseEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseEntity}. */
public interface CourseRepository extends JpaRepository<CourseEntity, UUID> {}
