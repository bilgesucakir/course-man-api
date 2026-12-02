-- V8: authentication support (docs 12 and 13).
-- Adds the DELETE_ACCOUNT code purpose, refresh token rotation fields and the columns
-- social sign-in (Google / Apple, part 2) needs. Runs in schema "courseman" (Flyway default schema).

-- One-time codes: a third purpose, "confirm deleting my account" (for accounts without a password).
alter table one_time_code drop constraint ck_one_time_code_purpose;
alter table one_time_code add constraint ck_one_time_code_purpose
    check (purpose in ('VERIFY_EMAIL', 'RESET_PASSWORD', 'DELETE_ACCOUNT'));
-- ix_one_time_code_account (account_id, purpose) from V1 stays. This partial index serves "the active code of an account".
create index ix_one_time_code_active on one_time_code (account_id, purpose, created_at desc) where used_at is null;

-- Refresh tokens: rotation marks the old token as used (reuse detection), plus an optional device name.
-- The indexes on account_id and family_id already exist from V1.
alter table refresh_token add column used_at timestamptz;
alter table refresh_token add column device_label varchar(100);

-- Auth identities: data kept for Google / Apple sign-in. All nullable, empty for EMAIL_PASSWORD.
alter table auth_identity add column provider_email public.citext;
alter table auth_identity add column provider_refresh_token_enc varchar(1024);
alter table auth_identity add column last_used_at timestamptz;
