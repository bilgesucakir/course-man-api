package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderInvitationEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ProviderInvitationEntity}. */
public interface ProviderInvitationRepository extends JpaRepository<ProviderInvitationEntity, UUID> {

    Optional<ProviderInvitationEntity> findByTokenHash(String tokenHash);

    Optional<ProviderInvitationEntity> findByIdAndProvider_Id(UUID id, UUID providerId);

    /** Not accepted and not revoked (it may be expired). */
    @Query("select i from ProviderInvitationEntity i where i.provider.id = :providerId and i.acceptedAt is null and i.revokedAt is null order by i.createdAt")
    List<ProviderInvitationEntity> findPending(@Param("providerId") UUID providerId);

    @Query("select i from ProviderInvitationEntity i where i.provider.id = :providerId and i.email = :email and i.acceptedAt is null and i.revokedAt is null")
    Optional<ProviderInvitationEntity> findPendingByEmail(@Param("providerId") UUID providerId, @Param("email") String email);

    @Query("select count(i) from ProviderInvitationEntity i where i.provider.id = :providerId and i.acceptedAt is null and i.revokedAt is null and i.expiresAt > :now")
    long countOpen(@Param("providerId") UUID providerId, @Param("now") Instant now);
}
