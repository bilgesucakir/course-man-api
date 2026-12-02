package com.courseman.api.repository.location;

import com.courseman.api.entity.location.LocationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link LocationEntity}. */
public interface LocationRepository extends JpaRepository<LocationEntity, UUID> {}
