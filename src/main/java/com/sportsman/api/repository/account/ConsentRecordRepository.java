package com.sportsman.api.repository.account;

import com.sportsman.api.entity.account.ConsentRecordEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ConsentRecordEntity}. */
public interface ConsentRecordRepository extends JpaRepository<ConsentRecordEntity, UUID> {}
