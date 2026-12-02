package com.courseman.api.repository.account;

import com.courseman.api.entity.account.AccountEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link AccountEntity}. */
public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    // email is citext, but a plain varchar parameter makes Postgres compare as text (case-sensitive).
    // The explicit cast keeps the lookup case-insensitive.
    @Query(value = "select * from account where email = cast(:email as citext)", nativeQuery = true)
    Optional<AccountEntity> findByEmail(@Param("email") String email);

    @Query(value = "select exists(select 1 from account where email = cast(:email as citext))", nativeQuery = true)
    boolean existsByEmail(@Param("email") String email);

    /** Invalidates every access token of the account (their {@code tv} claim no longer matches). Atomic in the database. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update AccountEntity a set a.tokenVersion = a.tokenVersion + 1 where a.id = :id")
    int bumpTokenVersion(@Param("id") UUID id);
}
