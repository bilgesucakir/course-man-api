package com.sportsman.api.repository.account;

import com.sportsman.api.entity.account.AccountBranchInterestEntity;
import com.sportsman.api.entity.account.AccountBranchInterestId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link AccountBranchInterestEntity}. */
public interface AccountBranchInterestRepository extends JpaRepository<AccountBranchInterestEntity, AccountBranchInterestId> {}
