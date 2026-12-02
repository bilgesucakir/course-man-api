package com.courseman.api.repository.reference;

import com.courseman.api.entity.reference.BranchAliasEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data repository for {@link BranchAliasEntity}. */
public interface BranchAliasRepository extends JpaRepository<BranchAliasEntity, Integer> {

    /** All aliases with their branch loaded, so callers can group them in memory (one query, no N+1). */
    @Query("select a from BranchAliasEntity a join fetch a.branch")
    List<BranchAliasEntity> findAllWithBranch();
}
