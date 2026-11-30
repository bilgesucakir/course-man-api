package com.sportsman.api.repository.reference;

import com.sportsman.api.entity.reference.NeighborhoodEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link NeighborhoodEntity}. */
public interface NeighborhoodRepository extends JpaRepository<NeighborhoodEntity, Integer> {}
