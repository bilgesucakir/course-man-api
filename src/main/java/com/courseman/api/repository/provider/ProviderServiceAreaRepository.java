package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderServiceAreaEntity;
import com.courseman.api.entity.provider.ProviderServiceAreaId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ProviderServiceAreaEntity}. */
public interface ProviderServiceAreaRepository extends JpaRepository<ProviderServiceAreaEntity, ProviderServiceAreaId> {

    @Query("select a from ProviderServiceAreaEntity a join fetch a.district d join fetch d.city where a.id.providerId = :providerId order by d.id")
    List<ProviderServiceAreaEntity> findByProviderId(@Param("providerId") UUID providerId);

    @Query("select count(a) > 0 from ProviderServiceAreaEntity a where a.id.providerId = :providerId")
    boolean existsForProvider(@Param("providerId") UUID providerId);
}
