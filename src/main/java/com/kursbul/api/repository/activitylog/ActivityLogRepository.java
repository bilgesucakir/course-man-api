package com.kursbul.api.repository.activitylog;

import com.kursbul.api.entity.activitylog.ActivityLogEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link ActivityLogEntity}. */
public interface ActivityLogRepository extends JpaRepository<ActivityLogEntity, Long>, JpaSpecificationExecutor<ActivityLogEntity> {

    /**
     * Account deletion (doc 07): removes the entries where the account is the actor or the subject, and the entries
     * about the account's applications (those have no foreign key to the account, so they are not cascaded).
     * Must run BEFORE the account and its applications are deleted.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            delete from activity_log
            where actor_account_id = :accountId
               or subject_account_id = :accountId
               or (target_type = 'APPLICATION' and target_id in (select id from application where account_id = :accountId))
            """, nativeQuery = true)
    int deleteAllForAccount(@Param("accountId") UUID accountId);

    /** Provider deletion (doc 15): removes the provider's own log. Entries with no provider scope stay. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "delete from activity_log where provider_id = :providerId", nativeQuery = true)
    int deleteAllForProvider(@Param("providerId") UUID providerId);
}
