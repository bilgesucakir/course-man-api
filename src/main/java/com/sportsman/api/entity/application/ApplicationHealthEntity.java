package com.sportsman.api.entity.application;

import com.sportsman.api.entity.common.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Height, weight and support needs, kept apart from the application (doc 12, section 7; doc 07: possibly special-category data).
 * <p>Shares the primary key with the application ({@code @MapsId}). Load only for the provider's application detail view, never in lists or stats; leave out of exports by default.
 */
@Entity
@Table(name = "application_health")
public class ApplicationHealthEntity extends AbstractEntity<UUID> {

    @Id
    @Column(name = "application_id")
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "application_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ApplicationEntity application;

    @Column(name = "height_cm", nullable = false)
    private Short heightCm;

    @Column(name = "weight_kg", nullable = false, precision = 5, scale = 1)
    private BigDecimal weightKg;

    @Column(name = "has_support_needs", nullable = false)
    private Boolean hasSupportNeeds;

    // TODO(phase 3): field-level encryption of this value is decided in phase 3. Stored as plain text until then.
    @Column(name = "support_needs_text", columnDefinition = "text")
    private String supportNeedsText;

    @Override
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public ApplicationEntity getApplication() {
        return application;
    }

    public void setApplication(ApplicationEntity application) {
        this.application = application;
    }

    public Short getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(Short heightCm) {
        this.heightCm = heightCm;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(BigDecimal weightKg) {
        this.weightKg = weightKg;
    }

    public Boolean getHasSupportNeeds() {
        return hasSupportNeeds;
    }

    public void setHasSupportNeeds(Boolean hasSupportNeeds) {
        this.hasSupportNeeds = hasSupportNeeds;
    }

    public String getSupportNeedsText() {
        return supportNeedsText;
    }

    public void setSupportNeedsText(String supportNeedsText) {
        this.supportNeedsText = supportNeedsText;
    }
}
