package com.sportsman.api.entity.common;

import jakarta.persistence.MappedSuperclass;
import org.hibernate.Hibernate;

/**
 * Root of all entities. equals / hashCode are based on the id only and are null-safe:
 * an entity without an id is equal only to itself. hashCode is constant per class so it
 * stays stable when the id is assigned on persist.
 *
 * @param <ID> type of the primary key
 */
@MappedSuperclass
public abstract class AbstractEntity<ID> {

    public abstract ID getId();

    @Override
    public final boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AbstractEntity<?> other)) {
            return false;
        }
        if (Hibernate.getClass(this) != Hibernate.getClass(other)) {
            return false;
        }
        ID id = getId();
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
