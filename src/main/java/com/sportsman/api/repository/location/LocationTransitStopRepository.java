package com.sportsman.api.repository.location;

import com.sportsman.api.entity.location.LocationTransitStopEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link LocationTransitStopEntity}. */
public interface LocationTransitStopRepository extends JpaRepository<LocationTransitStopEntity, UUID> {}
