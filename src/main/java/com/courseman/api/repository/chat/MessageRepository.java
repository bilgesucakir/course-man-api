package com.courseman.api.repository.chat;

import com.courseman.api.entity.chat.MessageEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link MessageEntity}. */
public interface MessageRepository extends JpaRepository<MessageEntity, UUID> {}
