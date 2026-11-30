package com.sportsman.api.repository.reference;

import java.util.Optional;
import com.sportsman.api.entity.reference.BranchCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link BranchCategoryEntity}. */
public interface BranchCategoryRepository extends JpaRepository<BranchCategoryEntity, Integer> {

    Optional<BranchCategoryEntity> findBySlug(String slug);
}
