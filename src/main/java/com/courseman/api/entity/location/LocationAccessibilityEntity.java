package com.courseman.api.entity.location;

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
 * Answers about venue accessibility (doc 12, section 4). PK (location_id, feature).
 * <p>Answering every active feature is required, having it is not (service rule); a missing row means unknown.
 */
@Entity
@Table(name = "location_accessibility")
public class LocationAccessibilityEntity extends AbstractEntity<LocationAccessibilityId> {

    @EmbeddedId
    private LocationAccessibilityId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("locationId")
    @JoinColumn(name = "location_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private LocationEntity location;

    @Column(name = "available", nullable = false)
    private Boolean available;

    @Override
    public LocationAccessibilityId getId() {
        return id;
    }

    public void setId(LocationAccessibilityId id) {
        this.id = id;
    }

    public LocationEntity getLocation() {
        return location;
    }

    public void setLocation(LocationEntity location) {
        this.location = location;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }
}
