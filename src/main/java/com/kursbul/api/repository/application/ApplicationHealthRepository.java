package com.kursbul.api.repository.application;

import com.kursbul.api.entity.application.ApplicationHealthEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ApplicationHealthEntity}. */
public interface ApplicationHealthRepository extends JpaRepository<ApplicationHealthEntity, UUID> {}
