package com.kursbul.api.repository.coursespace;

import com.kursbul.api.entity.coursespace.AnnouncementEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link AnnouncementEntity}. An announcement is always looked up together with its course (and the provider of the path on the staff side). */
public interface AnnouncementRepository extends JpaRepository<AnnouncementEntity, UUID> {

    Page<AnnouncementEntity> findByCourse_Id(UUID courseId, Pageable pageable);

    /** The staff side: foreign course or foreign provider means "not found". */
    Optional<AnnouncementEntity> findByIdAndCourse_IdAndCourse_Provider_Id(UUID id, UUID courseId, UUID providerId);

    /** The member side (the membership of the account is checked before): an announcement of another course is "not found". */
    Optional<AnnouncementEntity> findByIdAndCourse_Id(UUID id, UUID courseId);
}
