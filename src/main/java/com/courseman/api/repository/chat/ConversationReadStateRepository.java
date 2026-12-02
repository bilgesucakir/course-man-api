package com.courseman.api.repository.chat;

import com.courseman.api.entity.chat.ConversationReadStateEntity;
import com.courseman.api.entity.chat.ConversationReadStateId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ConversationReadStateEntity}. */
public interface ConversationReadStateRepository extends JpaRepository<ConversationReadStateEntity, ConversationReadStateId> {}
