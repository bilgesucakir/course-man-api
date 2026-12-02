package com.courseman.api.repository.account;

import com.courseman.api.entity.account.AccountBranchInterestEntity;
import com.courseman.api.entity.account.AccountBranchInterestId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link AccountBranchInterestEntity}. */
public interface AccountBranchInterestRepository extends JpaRepository<AccountBranchInterestEntity, AccountBranchInterestId> {}
