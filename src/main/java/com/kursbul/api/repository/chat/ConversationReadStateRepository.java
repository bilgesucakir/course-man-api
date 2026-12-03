package com.kursbul.api.repository.chat;

import com.kursbul.api.entity.chat.ConversationReadStateEntity;
import com.kursbul.api.entity.chat.ConversationReadStateId;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ConversationReadStateEntity}. */
public interface ConversationReadStateRepository extends JpaRepository<ConversationReadStateEntity, ConversationReadStateId> {

    /** Sets "read up to" for the account (only ever forward). One statement, so two requests at once cannot collide on the key. */
    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = "insert into conversation_read_state (conversation_id, account_id, last_read_at) values (:conversationId, :accountId, :at) "
            + "on conflict (conversation_id, account_id) do update set last_read_at = greatest(conversation_read_state.last_read_at, excluded.last_read_at)")
    void markReadUpTo(@Param("conversationId") UUID conversationId, @Param("accountId") UUID accountId, @Param("at") Instant at);
}
