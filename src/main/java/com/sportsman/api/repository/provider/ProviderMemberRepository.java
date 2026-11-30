package com.sportsman.api.repository.provider;

import com.sportsman.api.entity.provider.ProviderMemberEntity;
import com.sportsman.api.entity.provider.ProviderMemberId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderMemberEntity}. */
public interface ProviderMemberRepository extends JpaRepository<ProviderMemberEntity, ProviderMemberId> {}
