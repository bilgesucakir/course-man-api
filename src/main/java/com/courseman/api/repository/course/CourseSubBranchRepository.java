package com.courseman.api.repository.course;

import com.courseman.api.entity.course.CourseSubBranchEntity;
import com.courseman.api.entity.course.CourseSubBranchId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link CourseSubBranchEntity}. */
public interface CourseSubBranchRepository extends JpaRepository<CourseSubBranchEntity, CourseSubBranchId> {

    @Query("select s from CourseSubBranchEntity s join fetch s.subBranch where s.id.courseId = :courseId")
    List<CourseSubBranchEntity> findByCourseId(@Param("courseId") UUID courseId);
}
