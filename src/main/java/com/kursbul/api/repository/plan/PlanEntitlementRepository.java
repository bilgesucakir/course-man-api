package com.kursbul.api.repository.plan;

import com.kursbul.api.entity.plan.PlanEntitlementEntity;
import com.kursbul.api.entity.plan.PlanEntitlementId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link PlanEntitlementEntity}. */
public interface PlanEntitlementRepository extends JpaRepository<PlanEntitlementEntity, PlanEntitlementId> {}
