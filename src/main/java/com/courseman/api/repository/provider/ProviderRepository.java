package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderEntity}. */
public interface ProviderRepository extends JpaRepository<ProviderEntity, UUID> {}
