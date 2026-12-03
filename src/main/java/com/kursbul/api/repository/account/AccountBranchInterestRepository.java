package com.kursbul.api.repository.account;

import com.kursbul.api.entity.account.AccountBranchInterestEntity;
import com.kursbul.api.entity.account.AccountBranchInterestId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link AccountBranchInterestEntity}. */
public interface AccountBranchInterestRepository extends JpaRepository<AccountBranchInterestEntity, AccountBranchInterestId> {

    /** The interests of one account with branch and category loaded (open-in-view is off), ordered by branch id. */
    @Query("select i from AccountBranchInterestEntity i join fetch i.branch b join fetch b.category where i.id.accountId = :accountId order by b.id")
    List<AccountBranchInterestEntity> findOfAccount(@Param("accountId") UUID accountId);
}
