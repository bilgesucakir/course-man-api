package com.sportsman.api.repository.chat;

import com.sportsman.api.entity.chat.ConversationReadStateEntity;
import com.sportsman.api.entity.chat.ConversationReadStateId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ConversationReadStateEntity}. */
public interface ConversationReadStateRepository extends JpaRepository<ConversationReadStateEntity, ConversationReadStateId> {}
