package com.sportsman.api.repository.account;

import com.sportsman.api.entity.account.OneTimeCodeEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link OneTimeCodeEntity}. */
public interface OneTimeCodeRepository extends JpaRepository<OneTimeCodeEntity, UUID> {}
