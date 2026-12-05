-- V19: KVKK clean-up jobs and account settings (docs 07, 13, 17).
-- Runs in schema "kursbul" (Flyway default schema).

-- 1. Account language: the language of every email the API sends to this account. TR or EN, default TR.
alter table account add column language varchar(2) not null default 'TR';
alter table account add constraint ck_account_language check (language in ('TR', 'EN'));

-- 2. Change of email: the code is bound to the account and to the NEW address it was sent to. The address is cleared when
--    the code is used, and the retention job deletes expired codes, so a pending address does not stay in the table.
alter table one_time_code add column new_email public.citext;
alter table one_time_code drop constraint ck_one_time_code_purpose;
alter table one_time_code add constraint ck_one_time_code_purpose
    check (purpose in ('VERIFY_EMAIL', 'RESET_PASSWORD', 'DELETE_ACCOUNT', 'DELETE_PROVIDER', 'EMAIL_CHANGE_OLD', 'EMAIL_CHANGE_NEW'));

-- 3. The retention job scans these by age every night (the other tables have an index on the column already).
create index ix_one_time_code_expires_at on one_time_code (expires_at);
create index ix_conversation_last_message_at on conversation (last_message_at);
