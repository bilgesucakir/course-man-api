package com.courseman.api.entity.provider;

import com.courseman.api.entity.common.AbstractEntity;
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
 * Disability types a provider supports (doc 12, section 3). PK (provider_id, disability_type).
 */
@Entity
@Table(name = "provider_disability_type")
public class ProviderDisabilityTypeEntity extends AbstractEntity<ProviderDisabilityTypeId> {

    @EmbeddedId
    private ProviderDisabilityTypeId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("providerId")
    @JoinColumn(name = "provider_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ProviderEntity provider;

    @Override
    public ProviderDisabilityTypeId getId() {
        return id;
    }

    public void setId(ProviderDisabilityTypeId id) {
        this.id = id;
    }

    public ProviderEntity getProvider() {
        return provider;
    }

    public void setProvider(ProviderEntity provider) {
        this.provider = provider;
    }
}
