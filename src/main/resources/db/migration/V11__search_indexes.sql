-- V11: search and discovery (API step 5, docs 04 and 18).
-- Runs in schema "kursbul" (Flyway default schema). No columns change; this adds one SQL function and indexes.

-- 1. Turkish-insensitive text matching. fold_tr() lower-cases and replaces the Turkish letters (and the dotted / dotless
--    i pair) by their ASCII look-alikes, so "KISISEL", "kisisel" and "KİŞİSEL" all become "kisisel". The search code
--    folds the user's text with the same rules (Text.fold in Java) and compares folded text with folded text.
--    The character replacement is done first, so the result does not depend on the database collation's rules for I / İ.
--    IMMUTABLE on purpose: it is used in the trigram indexes below.
create function fold_tr(input_text text) returns text
    language sql immutable parallel safe strict
as $$
select lower(translate(input_text, 'İIıŞşĞğÜüÖöÇçâîûÂÎÛ', 'iiissgguuooccaiuaiu'))
$$;

-- 2. Trigram indexes on the folded text that "q" searches (LIKE '%word%'). The unfolded trigram indexes of V1 and V3
--    stay (other code may use them), they just cannot serve the folded search.
create index ix_course_name_fold_trgm on course using gin (fold_tr(name) public.gin_trgm_ops);
create index ix_course_custom_branch_fold_trgm on course using gin (fold_tr(custom_branch_name) public.gin_trgm_ops);
create index ix_provider_name_fold_trgm on provider using gin (fold_tr(name) public.gin_trgm_ops);
create index ix_branch_name_fold_trgm on branch using gin (fold_tr(name_tr) public.gin_trgm_ops);
create index ix_sub_branch_name_fold_trgm on sub_branch using gin (fold_tr(name_tr) public.gin_trgm_ops);
create index ix_branch_alias_fold_trgm on branch_alias using gin (fold_tr(alias) public.gin_trgm_ops);

-- 3. Public search only ever reads published courses: small partial indexes on the common entry points.
create index ix_course_published_type on course (type, branch_id) where status = 'PUBLISHED';
create index ix_course_published_at on course (published_at desc, id) where status = 'PUBLISHED';

-- 4. Provider search and the disability filter.
create index ix_provider_type on provider (provider_type);
create index ix_course_disability_type_type on course_disability_type (disability_type, course_id);

-- The GiST indexes on location.geo and district.centroid, and the foreign key indexes of course (branch, location,
-- provider), course_sub_branch, course_schedule_slot and location come from V1.
