package com.sportsman.api.repository.plan;

import com.sportsman.api.entity.plan.PlanEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link PlanEntity}. */
public interface PlanRepository extends JpaRepository<PlanEntity, UUID> {}
