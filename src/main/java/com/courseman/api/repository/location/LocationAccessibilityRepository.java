package com.courseman.api.repository.location;

import com.courseman.api.entity.location.LocationAccessibilityEntity;
import com.courseman.api.entity.location.LocationAccessibilityId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link LocationAccessibilityEntity}. */
public interface LocationAccessibilityRepository extends JpaRepository<LocationAccessibilityEntity, LocationAccessibilityId> {}
