-- V10: courses (API step 3, docs 12, 16 and research/course-types.md).
-- Runs in schema "courseman" (Flyway default schema). No course rows exist yet, so every constraint can be added directly.

-- 1. Lifecycle: a third status, ARCHIVED (ended courses stay for history, not editable, not in search). DRAFT <-> PUBLISHED -> ARCHIVED.
alter table course drop constraint ck_course_status;
alter table course add constraint ck_course_status check (status in ('DRAFT', 'PUBLISHED', 'ARCHIVED'));

-- 2. EDUCATION uses grades instead of ages (owner decision 2026-12-02).
--    grade_min / grade_max: 1..12 = school grades (1. to 12. sinif), 13 = university.
--    all_grade_levels = true means "all levels" (then both grades are null). A boolean is used instead of a fake
--    range 1..13 so that "all levels" stays distinguishable from "1st to university" and can be searched on its own.
alter table course add column grade_min smallint;
alter table course add column grade_max smallint;
alter table course add column all_grade_levels boolean not null default false;

-- 3. Age is required for every type except EDUCATION; EDUCATION has no age (grades instead).
alter table course alter column age_min drop not null;
alter table course add constraint ck_course_age_by_type check (
    (type = 'EDUCATION' and age_min is null and age_max is null)
    or (type <> 'EDUCATION' and age_min is not null));

-- 4. Grades: only EDUCATION has them; there either "all levels" or a range 1..13 with both ends set.
alter table course add constraint ck_course_grades check (
    (type = 'EDUCATION' and (
        (all_grade_levels and grade_min is null and grade_max is null)
        or (not all_grade_levels and grade_min between 1 and 13 and grade_max between grade_min and 13)))
    or (type <> 'EDUCATION' and not all_grade_levels and grade_min is null and grade_max is null));

-- 5. Sports-only fields (research/course-types.md): tryout, para flag, gender and health report. Outside SPORTS they are
--    always false / ALL. ("health report required" is sports only like height and weight: owner "to confirm".)
alter table course add constraint ck_course_sports_only check (
    type = 'SPORTS'
    or (not tryout_required and not is_para and not health_report_required and gender = 'ALL'));

-- 6. Price: free means no amount and no billing period; not free needs an amount above 0 and a billing period.
--    (V1 only had "amount not null when not free" and "amount >= 0".)
alter table course add constraint ck_course_price_free check (not is_free or (price_amount is null and billing_period is null));
alter table course add constraint ck_course_price_paid check (is_free or (price_amount > 0 and billing_period is not null));

-- 7. Capacity: at least 1 when given (V1 allowed 0).
alter table course drop constraint ck_course_capacity;
alter table course add constraint ck_course_capacity check (capacity is null or capacity >= 1);

-- 8. Other fee names: no empty names (names only, no amounts).
alter table course_other_fee add constraint ck_course_other_fee_name check (length(btrim(name)) > 0);

-- 9. The provider course list is sorted by last change (newest first), so it gets its own index.
create index ix_course_provider_updated on course (provider_id, updated_at desc);
