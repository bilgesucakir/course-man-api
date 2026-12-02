package com.courseman.api.repository.reference;

import com.courseman.api.entity.reference.BranchEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link BranchEntity}. */
public interface BranchRepository extends JpaRepository<BranchEntity, Integer> {
    Optional<BranchEntity> findBySlug(String slug);

    /** All active branches with their category loaded (no lazy loading later: open-in-view is off). */
    @Query("select b from BranchEntity b join fetch b.category where b.active = true")
    List<BranchEntity> findActiveWithCategory();

    /** One branch with its category (the course type comes from it). */
    @Query("select b from BranchEntity b join fetch b.category where b.id = :id")
    Optional<BranchEntity> findWithCategoryById(@Param("id") Integer id);
}
