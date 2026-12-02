package com.courseman.api.entity.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link ConversationReadStateEntity}.
 */
@Embeddable
public class ConversationReadStateId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    public ConversationReadStateId() {
    }

    public ConversationReadStateId(UUID conversationId, UUID accountId) {
        this.conversationId = conversationId;
        this.accountId = accountId;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public void setConversationId(UUID conversationId) {
        this.conversationId = conversationId;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ConversationReadStateId other)) {
            return false;
        }
        return Objects.equals(conversationId, other.conversationId)
                && Objects.equals(accountId, other.accountId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(conversationId, accountId);
    }
}
