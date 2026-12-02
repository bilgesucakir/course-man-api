package com.courseman.api.repository.application;

import com.courseman.api.entity.application.ApplicationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ApplicationEntity}. */
public interface ApplicationRepository extends JpaRepository<ApplicationEntity, UUID> {

    /** Applications to a course (any status). A course that has some cannot be deleted. */
    long countByCourse_Id(UUID courseId);
}
