package com.courseman.api.entity.account;

import com.courseman.api.entity.common.AbstractEntity;
import com.courseman.api.entity.reference.BranchEntity;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Branches a user is interested in (doc 12, section 2). PK (account_id, branch_id).
 */
@Entity
@Table(name = "account_branch_interest")
public class AccountBranchInterestEntity extends AbstractEntity<AccountBranchInterestId> {

    @EmbeddedId
    private AccountBranchInterestId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("accountId")
    @JoinColumn(name = "account_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AccountEntity account;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("branchId")
    @JoinColumn(name = "branch_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private BranchEntity branch;

    @Override
    public AccountBranchInterestId getId() {
        return id;
    }

    public void setId(AccountBranchInterestId id) {
        this.id = id;
    }

    public AccountEntity getAccount() {
        return account;
    }

    public void setAccount(AccountEntity account) {
        this.account = account;
    }

    public BranchEntity getBranch() {
        return branch;
    }

    public void setBranch(BranchEntity branch) {
        this.branch = branch;
    }
}
