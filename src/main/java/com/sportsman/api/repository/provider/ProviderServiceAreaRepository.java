package com.sportsman.api.repository.provider;

import com.sportsman.api.entity.provider.ProviderServiceAreaEntity;
import com.sportsman.api.entity.provider.ProviderServiceAreaId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderServiceAreaEntity}. */
public interface ProviderServiceAreaRepository extends JpaRepository<ProviderServiceAreaEntity, ProviderServiceAreaId> {}
