package com.sportsman.api.repository.reference;

import com.sportsman.api.entity.reference.BranchAliasEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link BranchAliasEntity}. */
public interface BranchAliasRepository extends JpaRepository<BranchAliasEntity, Integer> {}
