package com.sportsman.api.repository.reference;

import java.util.Optional;
import com.sportsman.api.entity.reference.CityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link CityEntity}. */
public interface CityRepository extends JpaRepository<CityEntity, Integer> {

    Optional<CityEntity> findBySlug(String slug);
}
