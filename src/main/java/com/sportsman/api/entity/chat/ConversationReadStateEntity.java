package com.sportsman.api.entity.chat;

import com.sportsman.api.entity.account.AccountEntity;
import com.sportsman.api.entity.common.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Last read time per account and conversation; the unread badge counts messages after it (doc 12, section 10). PK (conversation_id, account_id).
 */
@Entity
@Table(name = "conversation_read_state")
public class ConversationReadStateEntity extends AbstractEntity<ConversationReadStateId> {

    @EmbeddedId
    private ConversationReadStateId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("conversationId")
    @JoinColumn(name = "conversation_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ConversationEntity conversation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("accountId")
    @JoinColumn(name = "account_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AccountEntity account;

    @Column(name = "last_read_at", nullable = false)
    private Instant lastReadAt;

    @Override
    public ConversationReadStateId getId() {
        return id;
    }

    public void setId(ConversationReadStateId id) {
        this.id = id;
    }

    public ConversationEntity getConversation() {
        return conversation;
    }

    public void setConversation(ConversationEntity conversation) {
        this.conversation = conversation;
    }

    public AccountEntity getAccount() {
        return account;
    }

    public void setAccount(AccountEntity account) {
        this.account = account;
    }

    public Instant getLastReadAt() {
        return lastReadAt;
    }

    public void setLastReadAt(Instant lastReadAt) {
        this.lastReadAt = lastReadAt;
    }
}
