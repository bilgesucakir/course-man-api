package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderKeyPersonEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderKeyPersonEntity}. */
public interface ProviderKeyPersonRepository extends JpaRepository<ProviderKeyPersonEntity, UUID> {

    List<ProviderKeyPersonEntity> findByProvider_IdOrderBySortOrderAsc(UUID providerId);
}
