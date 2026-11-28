package com.sportsman.api.entity.account;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link AccountBranchInterestEntity}.
 */
@Embeddable
public class AccountBranchInterestId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "branch_id", nullable = false)
    private Integer branchId;

    public AccountBranchInterestId() {
    }

    public AccountBranchInterestId(UUID accountId, Integer branchId) {
        this.accountId = accountId;
        this.branchId = branchId;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AccountBranchInterestId other)) {
            return false;
        }
        return Objects.equals(accountId, other.accountId)
                && Objects.equals(branchId, other.branchId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(accountId, branchId);
    }
}
