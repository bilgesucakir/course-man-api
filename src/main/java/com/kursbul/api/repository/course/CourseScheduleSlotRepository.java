package com.kursbul.api.repository.course;

import com.kursbul.api.entity.course.CourseScheduleSlotEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseScheduleSlotEntity}. */
public interface CourseScheduleSlotRepository extends JpaRepository<CourseScheduleSlotEntity, UUID> {}
