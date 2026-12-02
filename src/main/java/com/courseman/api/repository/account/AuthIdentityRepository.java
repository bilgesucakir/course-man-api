package com.courseman.api.repository.account;

import com.courseman.api.entity.account.AuthIdentityEntity;
import com.courseman.api.entity.account.enums.AuthMethod;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link AuthIdentityEntity}. */
public interface AuthIdentityRepository extends JpaRepository<AuthIdentityEntity, UUID> {

    /** The social sign-in lookup: (GOOGLE | APPLE, provider subject). */
    Optional<AuthIdentityEntity> findByMethodAndSubject(AuthMethod method, String subject);

    Optional<AuthIdentityEntity> findByAccount_IdAndMethod(UUID accountId, AuthMethod method);

    boolean existsByAccount_IdAndMethod(UUID accountId, AuthMethod method);

    List<AuthIdentityEntity> findByAccount_Id(UUID accountId);

    long countByAccount_Id(UUID accountId);

    Optional<AuthIdentityEntity> findByIdAndAccount_Id(UUID id, UUID accountId);
}
