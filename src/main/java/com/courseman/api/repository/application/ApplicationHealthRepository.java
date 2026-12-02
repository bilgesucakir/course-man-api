package com.courseman.api.repository.application;

import com.courseman.api.entity.application.ApplicationHealthEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ApplicationHealthEntity}. */
public interface ApplicationHealthRepository extends JpaRepository<ApplicationHealthEntity, UUID> {}
