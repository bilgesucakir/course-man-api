package com.sportsman.api.repository.chat;

import com.sportsman.api.entity.chat.ConversationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link ConversationEntity}. */
public interface ConversationRepository extends JpaRepository<ConversationEntity, UUID> {}
