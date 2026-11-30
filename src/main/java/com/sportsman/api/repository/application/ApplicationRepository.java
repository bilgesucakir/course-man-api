package com.sportsman.api.repository.application;

import com.sportsman.api.entity.application.ApplicationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ApplicationEntity}. */
public interface ApplicationRepository extends JpaRepository<ApplicationEntity, UUID> {}
