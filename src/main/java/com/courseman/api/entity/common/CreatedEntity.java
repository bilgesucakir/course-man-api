package com.courseman.api.entity.common;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

/**
 * UUIDv7 id plus {@code created_at} (timestamptz, UTC), for tables that are never edited.
 */
@MappedSuperclass
public abstract class CreatedEntity extends UuidEntity {

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
