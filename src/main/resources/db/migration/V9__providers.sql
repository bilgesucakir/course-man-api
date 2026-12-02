-- V9: providers, managers, locations (API step 2, docs 12 and 15).
-- Runs in schema "courseman" (Flyway default schema).

-- 1. Seed plan DEFAULT: every feature enabled, no limits (null = unlimited). New providers get this plan (doc 12, section 12).
insert into plan (id, code, name, active)
values (gen_random_uuid(), 'DEFAULT', 'Varsayılan', true)
on conflict (code) do nothing;

insert into plan_entitlement (plan_id, feature_key, enabled, limit_value)
select p.id, f.feature_key, true, null
from plan p
cross join (values ('MAX_COURSES'), ('MAX_MANAGERS'), ('STATS_FUNNEL'), ('STATS_DEMAND_INSIGHTS'),
                   ('EXPORT_EXCEL'), ('REPORT_PDF'), ('COURSE_SPACE_EVENTS'), ('CHAT')) as f (feature_key)
where p.code = 'DEFAULT'
on conflict (plan_id, feature_key) do nothing;

-- 2. One-time codes: a fourth purpose, "confirm deleting my provider" (for owners without a password).
alter table one_time_code drop constraint ck_one_time_code_purpose;
alter table one_time_code add constraint ck_one_time_code_purpose
    check (purpose in ('VERIFY_EMAIL', 'RESET_PASSWORD', 'DELETE_ACCOUNT', 'DELETE_PROVIDER'));

-- 3. Manager invitations. The token is only stored as an HMAC hash (like refresh tokens), the raw token is only in the email.
create table provider_invitation (
    id            uuid          not null,
    provider_id   uuid          not null,
    email         public.citext not null,
    role          varchar(30)   not null,
    token_hash    varchar(128)  not null,
    invited_by    uuid,
    expires_at    timestamptz   not null,
    accepted_at   timestamptz,
    revoked_at    timestamptz,
    created_at    timestamptz   not null default now(),
    constraint pk_provider_invitation primary key (id),
    constraint uq_provider_invitation_token unique (token_hash),
    constraint fk_provider_invitation_provider foreign key (provider_id) references provider (id) on delete cascade,
    constraint fk_provider_invitation_invited_by foreign key (invited_by) references account (id) on delete set null,
    constraint ck_provider_invitation_role check (role in ('OWNER', 'STAFF')),
    constraint ck_provider_invitation_state check (accepted_at is null or revoked_at is null),
    constraint ck_provider_invitation_expiry check (expires_at > created_at)
);
create index ix_provider_invitation_provider on provider_invitation (provider_id);
-- At most one open (not accepted, not revoked) invitation per provider and email.
create unique index uq_provider_invitation_open on provider_invitation (provider_id, email)
    where accepted_at is null and revoked_at is null;
