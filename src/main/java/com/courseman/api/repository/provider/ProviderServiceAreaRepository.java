package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderServiceAreaEntity;
import com.courseman.api.entity.provider.ProviderServiceAreaId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderServiceAreaEntity}. */
public interface ProviderServiceAreaRepository extends JpaRepository<ProviderServiceAreaEntity, ProviderServiceAreaId> {}
