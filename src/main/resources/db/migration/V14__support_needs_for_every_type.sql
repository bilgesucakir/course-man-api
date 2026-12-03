-- V14: support needs can be given on applications of every course type (owner decision 2026-12-03).
-- Height and weight stay SPORTS only (enforced in the API), so they become nullable here; both are set or both are empty.
alter table application_health alter column height_cm drop not null;
alter table application_health alter column weight_kg drop not null;
alter table application_health add constraint ck_application_health_measures
    check ((height_cm is null) = (weight_kg is null));
