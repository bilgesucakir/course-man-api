package com.courseman.api.repository.provider;

import com.courseman.api.entity.provider.ProviderMemberEntity;
import com.courseman.api.entity.provider.ProviderMemberId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ProviderMemberEntity}. */
public interface ProviderMemberRepository extends JpaRepository<ProviderMemberEntity, ProviderMemberId> {}
