package com.courseman.api.repository.reference;

import com.courseman.api.entity.reference.BranchAliasEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link BranchAliasEntity}. */
public interface BranchAliasRepository extends JpaRepository<BranchAliasEntity, Integer> {}
