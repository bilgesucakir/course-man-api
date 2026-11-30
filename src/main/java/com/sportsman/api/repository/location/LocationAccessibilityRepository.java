package com.sportsman.api.repository.location;

import com.sportsman.api.entity.location.LocationAccessibilityEntity;
import com.sportsman.api.entity.location.LocationAccessibilityId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link LocationAccessibilityEntity}. */
public interface LocationAccessibilityRepository extends JpaRepository<LocationAccessibilityEntity, LocationAccessibilityId> {}
