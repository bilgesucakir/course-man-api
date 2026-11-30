package com.sportsman.api.repository.course;

import com.sportsman.api.entity.course.CourseEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseEntity}. */
public interface CourseRepository extends JpaRepository<CourseEntity, UUID> {}
