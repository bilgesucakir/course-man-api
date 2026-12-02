package com.courseman.api.repository.location;

import com.courseman.api.entity.location.LocationTransitStopEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link LocationTransitStopEntity}. */
public interface LocationTransitStopRepository extends JpaRepository<LocationTransitStopEntity, UUID> {

    List<LocationTransitStopEntity> findByLocation_IdInOrderByCreatedAtAsc(Collection<UUID> locationIds);

    Optional<LocationTransitStopEntity> findByIdAndLocation_Id(UUID id, UUID locationId);

    long countByLocation_Id(UUID locationId);
}
