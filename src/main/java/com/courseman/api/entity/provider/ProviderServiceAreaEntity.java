package com.courseman.api.entity.provider;

import com.courseman.api.entity.common.AbstractEntity;
import com.courseman.api.entity.reference.DistrictEntity;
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
 * Districts served by individuals without a venue (doc 12, section 3). PK (provider_id, district_id).
 */
@Entity
@Table(name = "provider_service_area")
public class ProviderServiceAreaEntity extends AbstractEntity<ProviderServiceAreaId> {

    @EmbeddedId
    private ProviderServiceAreaId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("providerId")
    @JoinColumn(name = "provider_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ProviderEntity provider;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("districtId")
    @JoinColumn(name = "district_id")
    private DistrictEntity district;

    @Override
    public ProviderServiceAreaId getId() {
        return id;
    }

    public void setId(ProviderServiceAreaId id) {
        this.id = id;
    }

    public ProviderEntity getProvider() {
        return provider;
    }

    public void setProvider(ProviderEntity provider) {
        this.provider = provider;
    }

    public DistrictEntity getDistrict() {
        return district;
    }

    public void setDistrict(DistrictEntity district) {
        this.district = district;
    }
}
