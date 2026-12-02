package com.courseman.api.entity.plan;

import com.courseman.api.entity.common.AbstractEntity;
import jakarta.persistence.Column;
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
 * Feature switches and limits per plan (doc 12, section 12). PK (plan_id, feature_key). A null limit means unlimited.
 */
@Entity
@Table(name = "plan_entitlement")
public class PlanEntitlementEntity extends AbstractEntity<PlanEntitlementId> {

    @EmbeddedId
    private PlanEntitlementId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("planId")
    @JoinColumn(name = "plan_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private PlanEntity plan;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;

    @Column(name = "limit_value")
    private Integer limitValue;

    @Override
    public PlanEntitlementId getId() {
        return id;
    }

    public void setId(PlanEntitlementId id) {
        this.id = id;
    }

    public PlanEntity getPlan() {
        return plan;
    }

    public void setPlan(PlanEntity plan) {
        this.plan = plan;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Integer getLimitValue() {
        return limitValue;
    }

    public void setLimitValue(Integer limitValue) {
        this.limitValue = limitValue;
    }
}
