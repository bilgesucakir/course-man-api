-- Monthly summary email (doc 24, "Monthly emailed summary"; doc 10 section 2).
-- 1. Per-provider switch. Default ON: the owner wants providers to get the report unless they opt out.
alter table provider add column monthly_summary_email boolean not null default true;

-- 2. One row per provider and month that has been sent, so a rerun of the job never sends twice.
--    month = the first day of the reported calendar month (Europe/Istanbul). No personal data.
create table monthly_summary_sent (
    provider_id uuid        not null,
    month       date        not null,
    sent_at     timestamptz not null,
    constraint pk_monthly_summary_sent primary key (provider_id, month),
    constraint fk_monthly_summary_sent_provider foreign key (provider_id) references provider (id) on delete cascade,
    constraint ck_monthly_summary_sent_month check (extract(day from month) = 1)
);
