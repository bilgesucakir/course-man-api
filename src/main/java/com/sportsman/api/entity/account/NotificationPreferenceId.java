package com.sportsman.api.entity.account;

import com.sportsman.api.entity.common.enums.NotificationChannel;
import com.sportsman.api.entity.common.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link NotificationPreferenceEntity}.
 */
@Embeddable
public class NotificationPreferenceId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 30)
    private NotificationType notificationType;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 30)
    private NotificationChannel channel;

    public NotificationPreferenceId() {
    }

    public NotificationPreferenceId(UUID accountId, NotificationType notificationType, NotificationChannel channel) {
        this.accountId = accountId;
        this.notificationType = notificationType;
        this.channel = channel;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    public NotificationType getNotificationType() {
        return notificationType;
    }

    public void setNotificationType(NotificationType notificationType) {
        this.notificationType = notificationType;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public void setChannel(NotificationChannel channel) {
        this.channel = channel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof NotificationPreferenceId other)) {
            return false;
        }
        return Objects.equals(accountId, other.accountId)
                && Objects.equals(notificationType, other.notificationType)
                && Objects.equals(channel, other.channel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(accountId, notificationType, channel);
    }
}
