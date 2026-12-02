package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderDisabilityTypeEntity;
import com.courseman.api.entity.provider.ProviderDisabilityTypeId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderDisabilityTypeEntity}. */
public interface ProviderDisabilityTypeRepository extends JpaRepository<ProviderDisabilityTypeEntity, ProviderDisabilityTypeId> {}
