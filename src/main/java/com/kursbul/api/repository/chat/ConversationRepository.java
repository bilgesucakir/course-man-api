package com.kursbul.api.repository.chat;

import com.kursbul.api.entity.chat.ConversationEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data repository for {@link ConversationEntity}. Every lookup of one thread is scoped by its side (the account of
 * the path, or the provider of the path), so another side's thread is a 404. Everything the mappers show is loaded with the thread.
 */
public interface ConversationRepository extends JpaRepository<ConversationEntity, UUID> {

    @EntityGraph(attributePaths = {"provider", "userAccount", "course"})
    Optional<ConversationEntity> findByIdAndUserAccount_Id(UUID id, UUID accountId);

    @EntityGraph(attributePaths = {"provider", "userAccount", "course"})
    Optional<ConversationEntity> findByIdAndProvider_Id(UUID id, UUID providerId);

    @EntityGraph(attributePaths = {"provider", "userAccount", "course"})
    Optional<ConversationEntity> findByProvider_IdAndUserAccount_Id(UUID providerId, UUID accountId);

    @EntityGraph(attributePaths = {"provider", "userAccount", "course"})
    Page<ConversationEntity> findByUserAccount_Id(UUID accountId, Pageable pageable);

    /** The threads the user blocked (the provider's own block is not the user's business), newest block first. */
    @EntityGraph(attributePaths = {"provider"})
    @Query("select c from ConversationEntity c where c.userAccount.id = :accountId and c.userBlockedAt is not null order by c.userBlockedAt desc, c.id desc")
    List<ConversationEntity> findBlockedByUser(@Param("accountId") UUID accountId);

    @EntityGraph(attributePaths = {"provider", "userAccount", "course"})
    Page<ConversationEntity> findByProvider_Id(UUID providerId, Pageable pageable);
}
