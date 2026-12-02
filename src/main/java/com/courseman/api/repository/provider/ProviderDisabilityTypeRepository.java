package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderDisabilityTypeEntity;
import com.courseman.api.entity.provider.ProviderDisabilityTypeId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ProviderDisabilityTypeEntity}. */
public interface ProviderDisabilityTypeRepository extends JpaRepository<ProviderDisabilityTypeEntity, ProviderDisabilityTypeId> {

    @Query("select t from ProviderDisabilityTypeEntity t where t.id.providerId = :providerId")
    List<ProviderDisabilityTypeEntity> findByProviderId(@Param("providerId") UUID providerId);
}
