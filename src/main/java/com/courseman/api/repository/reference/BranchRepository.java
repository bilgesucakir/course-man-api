package com.courseman.api.repository.reference;

import java.util.Optional;
import com.courseman.api.entity.reference.BranchEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link BranchEntity}. */
public interface BranchRepository extends JpaRepository<BranchEntity, Integer> {

    Optional<BranchEntity> findBySlug(String slug);
}
