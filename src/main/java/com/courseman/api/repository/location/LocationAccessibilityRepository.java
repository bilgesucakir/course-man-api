package com.courseman.api.repository.location;

import com.courseman.api.entity.location.LocationAccessibilityEntity;
import com.courseman.api.entity.location.LocationAccessibilityId;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link LocationAccessibilityEntity}. */
public interface LocationAccessibilityRepository extends JpaRepository<LocationAccessibilityEntity, LocationAccessibilityId> {

    @Query("select a from LocationAccessibilityEntity a where a.id.locationId in :locationIds")
    List<LocationAccessibilityEntity> findForLocations(@Param("locationIds") Collection<UUID> locationIds);
}
