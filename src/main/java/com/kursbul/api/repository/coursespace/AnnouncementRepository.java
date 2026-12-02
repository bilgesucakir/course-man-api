package com.kursbul.api.repository.coursespace;

import com.kursbul.api.entity.coursespace.AnnouncementEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link AnnouncementEntity}. */
public interface AnnouncementRepository extends JpaRepository<AnnouncementEntity, UUID> {}
