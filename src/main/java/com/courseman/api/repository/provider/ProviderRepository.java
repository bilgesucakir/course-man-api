package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ProviderEntity}. */
public interface ProviderRepository extends JpaRepository<ProviderEntity, UUID> {

    /** Loads the provider with a row lock: serialises member changes, so two owners cannot demote each other at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProviderEntity p where p.id = :id")
    Optional<ProviderEntity> findByIdForUpdate(@Param("id") UUID id);

    /** Deletes the row; the database cascades to members, key people, locations, courses, images and the rest. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ProviderEntity p where p.id = :id")
    int deleteProvider(@Param("id") UUID id);
}
