-- V20: "x people read this" on announcements and events (docs 06, 12, 20).
-- Runs in schema "kursbul" (Flyway default schema).
-- One row per (item, account): a member of the course read the announcement or event. Two tables instead of one with an
-- item type, so both sides are real foreign keys: a row is deleted with its item, or with its account.
-- The provider sees only counts of these rows; the account sees them in its data export (doc 17).

create table announcement_read (
    announcement_id uuid        not null,
    account_id      uuid        not null,
    read_at         timestamptz not null default now(),
    constraint pk_announcement_read primary key (announcement_id, account_id),
    constraint fk_announcement_read_announcement foreign key (announcement_id) references announcement (id) on delete cascade,
    constraint fk_announcement_read_account foreign key (account_id) references account (id) on delete cascade
);
create index ix_announcement_read_account on announcement_read (account_id);

create table event_read (
    event_id   uuid        not null,
    account_id uuid        not null,
    read_at    timestamptz not null default now(),
    constraint pk_event_read primary key (event_id, account_id),
    constraint fk_event_read_event foreign key (event_id) references course_event (id) on delete cascade,
    constraint fk_event_read_account foreign key (account_id) references account (id) on delete cascade
);
create index ix_event_read_account on event_read (account_id);
