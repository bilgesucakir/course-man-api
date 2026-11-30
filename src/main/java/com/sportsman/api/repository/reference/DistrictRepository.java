package com.sportsman.api.repository.reference;

import java.util.Optional;
import com.sportsman.api.entity.reference.DistrictEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link DistrictEntity}. */
public interface DistrictRepository extends JpaRepository<DistrictEntity, Integer> {

    Optional<DistrictEntity> findByCity_IdAndSlug(Integer cityId, String slug);
}
