package com.sportsman.api.entity.provider;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link ProviderServiceAreaEntity}.
 */
@Embeddable
public class ProviderServiceAreaId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "provider_id", nullable = false)
    private UUID providerId;

    @Column(name = "district_id", nullable = false)
    private Integer districtId;

    public ProviderServiceAreaId() {
    }

    public ProviderServiceAreaId(UUID providerId, Integer districtId) {
        this.providerId = providerId;
        this.districtId = districtId;
    }

    public UUID getProviderId() {
        return providerId;
    }

    public void setProviderId(UUID providerId) {
        this.providerId = providerId;
    }

    public Integer getDistrictId() {
        return districtId;
    }

    public void setDistrictId(Integer districtId) {
        this.districtId = districtId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProviderServiceAreaId other)) {
            return false;
        }
        return Objects.equals(providerId, other.providerId)
                && Objects.equals(districtId, other.districtId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(providerId, districtId);
    }
}
