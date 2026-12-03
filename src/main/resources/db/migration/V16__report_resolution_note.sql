-- V16: admin handling of reports (API step 9b, doc 23).
-- The admin may leave a short note when a report is resolved or dismissed. Free text typed by the admin: it must not
-- hold personal data (the admin API says so; the note is never shown to the reporter).
alter table report add column resolution_note varchar(500);
