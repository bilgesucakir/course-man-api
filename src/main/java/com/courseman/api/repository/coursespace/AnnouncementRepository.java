package com.courseman.api.repository.coursespace;

import com.courseman.api.entity.coursespace.AnnouncementEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link AnnouncementEntity}. */
public interface AnnouncementRepository extends JpaRepository<AnnouncementEntity, UUID> {}
