package com.courseman.api.repository.account;

import com.courseman.api.entity.account.RefreshTokenEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link RefreshTokenEntity}. */
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {}
