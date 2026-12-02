package com.courseman.api.repository.reference;

import com.courseman.api.entity.reference.SubBranchEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link SubBranchEntity}. */
public interface SubBranchRepository extends JpaRepository<SubBranchEntity, Integer> {

    /** All active sub-branches with their branch loaded, so callers can group them in memory (one query, no N+1). */
    @Query("select s from SubBranchEntity s join fetch s.branch where s.active = true")
    List<SubBranchEntity> findActiveWithBranch();

    /** The given sub-branches with their branch loaded. */
    @Query("select s from SubBranchEntity s join fetch s.branch where s.id in :ids")
    List<SubBranchEntity> findWithBranchByIdIn(@Param("ids") Collection<Integer> ids);
}
