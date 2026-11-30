package com.sportsman.api.repository.course;

import com.sportsman.api.entity.course.CourseSubBranchEntity;
import com.sportsman.api.entity.course.CourseSubBranchId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CourseSubBranchEntity}. */
public interface CourseSubBranchRepository extends JpaRepository<CourseSubBranchEntity, CourseSubBranchId> {}
