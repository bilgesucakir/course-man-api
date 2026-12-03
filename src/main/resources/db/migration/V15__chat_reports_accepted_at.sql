-- V15: chat and reports (API step 8, doc 21) and application.accepted_at (doc 09 Q63).
-- Runs in schema "kursbul" (Flyway default schema). The chat and report tables already exist (V1); this adds one
-- column and a few indexes.

-- 1. application.accepted_at: the moment the application became ACCEPTED. Set by the accept action. It is kept when the
--    student later leaves or is removed, so a future review rule ("accepted for at least 30 / 60 days") can be measured.
alter table application add column accepted_at timestamptz;

-- Backfill (BACKFILL-ACCEPTED-AT): an ACCEPTED row was last changed when it was accepted, so updated_at is the acceptance
-- time. LEFT and REMOVED rows can only come from ACCEPTED; their updated_at is the time they ended, which is later than
-- the acceptance, so for them accepted_at is an upper bound (the safe side for a "stayed at least N days" rule).
update application set accepted_at = updated_at where status in ('ACCEPTED', 'LEFT', 'REMOVED') and accepted_at is null;

-- 2. The provider's thread list: newest activity first (the user's list has ix_conversation_user from V1).
create index ix_conversation_provider_activity on conversation (provider_id, last_message_at desc);

-- 3. One OPEN report per reporter and target. The service checks first (409 ALREADY_REPORTED); this index closes the race.
create unique index uq_report_open_per_reporter_target on report (reporter_account_id, target_type, target_id) where status = 'OPEN';

-- 4. Coalescing of NEW_MESSAGE notifications: "does this account already have an unread notice for this conversation?"
create index ix_notification_unread_message on notification (account_id, (payload ->> 'conversationId'))
    where type = 'NEW_MESSAGE' and read_at is null;
