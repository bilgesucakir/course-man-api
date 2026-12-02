package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderMemberEntity;
import com.courseman.api.entity.provider.ProviderMemberId;
import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import java.util.List;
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

    /** Providers where this account is an OWNER and no other OWNER exists. Deleting the account would orphan them. */
    @Query("""
            select m.id.providerId from ProviderMemberEntity m
            where m.id.accountId = :accountId and m.role = :ownerRole
              and not exists (select 1 from ProviderMemberEntity o
                              where o.id.providerId = m.id.providerId and o.role = :ownerRole and o.id.accountId <> :accountId)
            """)
    List<UUID> findProviderIdsWhereSoleOwner(@Param("accountId") UUID accountId, @Param("ownerRole") ProviderMemberRole ownerRole);
}
