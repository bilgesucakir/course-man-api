package com.courseman.api.entity.provider;

import com.courseman.api.entity.common.enums.DisabilityType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link ProviderDisabilityTypeEntity}.
 */
@Embeddable
public class ProviderDisabilityTypeId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "provider_id", nullable = false)
    private UUID providerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "disability_type", nullable = false, length = 30)
    private DisabilityType disabilityType;

    public ProviderDisabilityTypeId() {
    }

    public ProviderDisabilityTypeId(UUID providerId, DisabilityType disabilityType) {
        this.providerId = providerId;
        this.disabilityType = disabilityType;
    }

    public UUID getProviderId() {
        return providerId;
    }

    public void setProviderId(UUID providerId) {
        this.providerId = providerId;
    }

    public DisabilityType getDisabilityType() {
        return disabilityType;
    }

    public void setDisabilityType(DisabilityType disabilityType) {
        this.disabilityType = disabilityType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProviderDisabilityTypeId other)) {
            return false;
        }
        return Objects.equals(providerId, other.providerId)
                && Objects.equals(disabilityType, other.disabilityType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(providerId, disabilityType);
    }
}
