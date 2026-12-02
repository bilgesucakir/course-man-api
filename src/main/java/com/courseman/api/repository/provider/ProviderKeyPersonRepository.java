package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderKeyPersonEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderKeyPersonEntity}. */
public interface ProviderKeyPersonRepository extends JpaRepository<ProviderKeyPersonEntity, UUID> {}
