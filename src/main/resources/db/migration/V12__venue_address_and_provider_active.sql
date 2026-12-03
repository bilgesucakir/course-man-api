-- V12: optional exact venue address with a public/hidden switch, and an admin switch on providers (owner decisions Q61, Q62).
-- Runs in schema "kursbul" (Flyway default schema).

-- 1. The exact street address is optional. il / ilce / mahalle stay the mandatory place (enforced in the API: existing rows may
--    have no neighbourhood, so there is no NOT NULL on neighborhood_id).
alter table location alter column address_line drop not null;

-- 2. show_exact_address: when true the public pages show label, address and the map pin. Default false = only il / ilce / mahalle.
alter table location add column show_exact_address boolean not null default false;
alter table location add constraint ck_location_exact_address check (not show_exact_address or address_line is not null);

-- 3. Provider switch set by admins (API step 9). Inactive providers and their courses are hidden from the public.
alter table provider add column active boolean not null default true;
