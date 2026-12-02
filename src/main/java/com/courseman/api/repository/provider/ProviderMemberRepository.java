package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderMemberEntity;
import com.courseman.api.entity.provider.ProviderMemberId;
import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ProviderMemberEntity}. */
public interface ProviderMemberRepository extends JpaRepository<ProviderMemberEntity, ProviderMemberId> {

    @Query("select count(m) > 0 from ProviderMemberEntity m where m.id.providerId = :providerId and m.id.accountId = :accountId")
    boolean isMember(@Param("providerId") UUID providerId, @Param("accountId") UUID accountId);

    @Query("select count(m) > 0 from ProviderMemberEntity m where m.id.providerId = :providerId and m.id.accountId = :accountId and m.role = :role")
    boolean hasRole(@Param("providerId") UUID providerId, @Param("accountId") UUID accountId, @Param("role") ProviderMemberRole role);

    @Query("select m from ProviderMemberEntity m join fetch m.account where m.id.providerId = :providerId order by m.createdAt")
    List<ProviderMemberEntity> findAllWithAccount(@Param("providerId") UUID providerId);

    @Query("select m from ProviderMemberEntity m where m.id.accountId = :accountId")
    Optional<ProviderMemberEntity> findByAccountId(@Param("accountId") UUID accountId);

    @Query("select count(m) from ProviderMemberEntity m where m.id.providerId = :providerId and m.role = :role")
    long countByRole(@Param("providerId") UUID providerId, @Param("role") ProviderMemberRole role);

    @Query("select count(m) from ProviderMemberEntity m where m.id.providerId = :providerId")
    long countMembers(@Param("providerId") UUID providerId);

    /** Providers where this account is an OWNER and no other OWNER exists. Deleting the account would orphan them. */
    @Query("""
            select m.id.providerId from ProviderMemberEntity m
            where m.id.accountId = :accountId and m.role = :ownerRole
              and not exists (select 1 from ProviderMemberEntity o
                              where o.id.providerId = m.id.providerId and o.role = :ownerRole and o.id.accountId <> :accountId)
            """)
    List<UUID> findProviderIdsWhereSoleOwner(@Param("accountId") UUID accountId, @Param("ownerRole") ProviderMemberRole ownerRole);
}
