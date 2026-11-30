package com.sportsman.api.repository.account;

import com.sportsman.api.entity.account.AuthIdentityEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link AuthIdentityEntity}. */
public interface AuthIdentityRepository extends JpaRepository<AuthIdentityEntity, UUID> {}
