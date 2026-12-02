package com.courseman.api.repository.reference;

import java.util.List;
import java.util.Optional;
import com.courseman.api.entity.reference.BranchCategoryEntity;
import com.courseman.api.entity.reference.enums.CourseType;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link BranchCategoryEntity}. */
public interface BranchCategoryRepository extends JpaRepository<BranchCategoryEntity, Integer> {

    List<BranchCategoryEntity> findByActiveTrue();

    Optional<BranchCategoryEntity> findBySlug(String slug);

    List<BranchCategoryEntity> findByTypeOrderBySortOrder(CourseType type);
}
