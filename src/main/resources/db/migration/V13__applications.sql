-- V13: applications (API step 6, docs 05 and 19). Runs in schema "kursbul" (Flyway default schema).

-- 1. School grade of the applicant, asked only for EDUCATION courses (doc 09 Q46): 1 to 12 = school grades, 13 = university.
--    That it is only set for EDUCATION courses is checked in the service (the table does not know the course type).
alter table application add column applicant_grade smallint;
alter table application add constraint ck_application_applicant_grade check (applicant_grade is null or applicant_grade between 1 and 13);

-- 2. "Same applicant" ignores case and Turkish letters (doc 05 Rules): the unique index of V1 used lower(), which does not
--    treat "IŞIL" and "ışıl" as equal. fold_tr() (V11) is immutable, so it can be used in an index.
drop index uq_application_active_per_applicant;
create unique index uq_application_active_per_applicant on application (
    course_id, account_id, fold_tr(applicant_first_name), fold_tr(applicant_last_name), applicant_birth_date)
    where status in ('SUBMITTED', 'IN_REVIEW', 'TRYOUT_PENDING', 'ACCEPTED');

-- 3. Başvurularım (newest first) and the daily limit (count of an account's applications of the last 24 hours).
create index ix_application_account_submitted on application (account_id, submitted_at desc);

-- 4. The provider's list (by course, newest first). ix_application_course (course_id, status) from V1 stays.
create index ix_application_course_submitted on application (course_id, submitted_at desc);
