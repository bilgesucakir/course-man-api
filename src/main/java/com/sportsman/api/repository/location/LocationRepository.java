package com.sportsman.api.repository.location;

import com.sportsman.api.entity.location.LocationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link LocationEntity}. */
public interface LocationRepository extends JpaRepository<LocationEntity, UUID> {}
