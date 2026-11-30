package com.sportsman.api.repository.application;

import com.sportsman.api.entity.application.ApplicationHealthEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ApplicationHealthEntity}. */
public interface ApplicationHealthRepository extends JpaRepository<ApplicationHealthEntity, UUID> {}
