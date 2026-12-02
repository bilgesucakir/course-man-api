package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ImageEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ImageEntity}. */
public interface ImageRepository extends JpaRepository<ImageEntity, UUID> {}
