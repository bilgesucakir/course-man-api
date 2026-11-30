package com.sportsman.api.repository.provider;

import com.sportsman.api.entity.provider.ProviderDisabilityTypeEntity;
import com.sportsman.api.entity.provider.ProviderDisabilityTypeId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderDisabilityTypeEntity}. */
public interface ProviderDisabilityTypeRepository extends JpaRepository<ProviderDisabilityTypeEntity, ProviderDisabilityTypeId> {}
