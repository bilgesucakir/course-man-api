package com.sportsman.api.repository.coursespace;

import com.sportsman.api.entity.coursespace.CourseEventEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseEventEntity}. */
public interface CourseEventRepository extends JpaRepository<CourseEventEntity, UUID> {}
