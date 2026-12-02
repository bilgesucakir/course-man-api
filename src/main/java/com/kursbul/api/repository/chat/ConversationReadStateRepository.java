package com.kursbul.api.repository.chat;

import com.kursbul.api.entity.chat.ConversationReadStateEntity;
import com.kursbul.api.entity.chat.ConversationReadStateId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ConversationReadStateEntity}. */
public interface ConversationReadStateRepository extends JpaRepository<ConversationReadStateEntity, ConversationReadStateId> {}
