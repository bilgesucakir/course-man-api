package com.sportsman.api.repository.provider;

import com.sportsman.api.entity.provider.ProviderEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderEntity}. */
public interface ProviderRepository extends JpaRepository<ProviderEntity, UUID> {}
