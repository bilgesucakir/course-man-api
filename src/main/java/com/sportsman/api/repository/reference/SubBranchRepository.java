package com.sportsman.api.repository.reference;

import com.sportsman.api.entity.reference.SubBranchEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link SubBranchEntity}. */
public interface SubBranchRepository extends JpaRepository<SubBranchEntity, Integer> {}
