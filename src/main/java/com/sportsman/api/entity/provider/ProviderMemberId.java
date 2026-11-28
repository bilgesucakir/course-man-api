package com.sportsman.api.entity.provider;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link ProviderMemberEntity}.
 */
@Embeddable
public class ProviderMemberId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "provider_id", nullable = false)
    private UUID providerId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    public ProviderMemberId() {
    }

    public ProviderMemberId(UUID providerId, UUID accountId) {
        this.providerId = providerId;
        this.accountId = accountId;
    }

    public UUID getProviderId() {
        return providerId;
    }

    public void setProviderId(UUID providerId) {
        this.providerId = providerId;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProviderMemberId other)) {
            return false;
        }
        return Objects.equals(providerId, other.providerId)
                && Objects.equals(accountId, other.accountId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(providerId, accountId);
    }
}
