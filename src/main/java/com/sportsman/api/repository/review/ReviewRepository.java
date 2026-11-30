package com.sportsman.api.repository.review;

import com.sportsman.api.entity.review.ReviewEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ReviewEntity}. */
public interface ReviewRepository extends JpaRepository<ReviewEntity, UUID> {}
