package com.kursbul.api.repository.review;

import com.kursbul.api.entity.review.ReviewEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ReviewEntity}. */
public interface ReviewRepository extends JpaRepository<ReviewEntity, UUID> {}
