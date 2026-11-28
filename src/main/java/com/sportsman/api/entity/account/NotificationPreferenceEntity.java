package com.sportsman.api.entity.account;

import com.sportsman.api.entity.common.AbstractEntity;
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
 * Per account, notification type and channel. A missing row means the default (doc 12, section 2).
 * <p>PK (account_id, notification_type, channel).
 */
@Entity
@Table(name = "notification_preference")
public class NotificationPreferenceEntity extends AbstractEntity<NotificationPreferenceId> {

    @EmbeddedId
    private NotificationPreferenceId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("accountId")
    @JoinColumn(name = "account_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AccountEntity account;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;

    @Override
    public NotificationPreferenceId getId() {
        return id;
    }

    public void setId(NotificationPreferenceId id) {
        this.id = id;
    }

    public AccountEntity getAccount() {
        return account;
    }

    public void setAccount(AccountEntity account) {
        this.account = account;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
