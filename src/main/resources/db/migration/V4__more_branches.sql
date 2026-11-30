-- V4: branches missing from the V3 seed, added from the owner's federation list. Spec: docs/research/branch-list.md.

-- ---------------------------------------------------------------------------
-- Seed: branches
-- ---------------------------------------------------------------------------

insert into branch (category_id, slug, name_tr, name_en, featured) values
    ((select id from branch_category where slug = 'takim-sporlari'), 'beyzbol', 'Beyzbol', 'Baseball', false),
    ((select id from branch_category where slug = 'takim-sporlari'), 'softbol', 'Softbol', 'Softball', false),
    ((select id from branch_category where slug = 'takim-sporlari'), 'korfbol', 'Korfbol', 'Korfball', false),
    ((select id from branch_category where slug = 'takim-sporlari'), 'kriket', 'Kriket', 'Cricket', false),
    ((select id from branch_category where slug = 'raket-sporlari'), 'pickleball', 'Pickleball', 'Pickleball', false),
    ((select id from branch_category where slug = 'dovus-sporlari'), 'geleneksel-guresler', 'Geleneksel Güreşler', 'Traditional Wrestling', false),
    ((select id from branch_category where slug = 'diger'), 'bilek-guresi', 'Bilek Güreşi', 'Arm Wrestling', false),
    ((select id from branch_category where slug = 'diger'), 'halter', 'Halter', 'Weightlifting', false);

-- ---------------------------------------------------------------------------
-- Seed: sub-branches
-- ---------------------------------------------------------------------------

insert into sub_branch (branch_id, slug, name_tr, name_en) values
    ((select id from branch where slug = 'beyzbol'), 'beyzbol', 'Beyzbol', 'Baseball'),
    ((select id from branch where slug = 'beyzbol'), 'beyzbol5', 'Beyzbol5', 'Baseball5'),
    ((select id from branch where slug = 'geleneksel-guresler'), 'yagli-gures', 'Yağlı Güreş', 'Oil Wrestling'),
    ((select id from branch where slug = 'geleneksel-guresler'), 'aba-guresi', 'Aba Güreşi', 'Aba Wrestling'),
    ((select id from branch where slug = 'geleneksel-guresler'), 'karakucak', 'Karakucak', 'Karakucak Wrestling'),
    ((select id from branch where slug = 'geleneksel-guresler'), 'kusak-guresi', 'Kuşak Güreşi', 'Belt Wrestling'),
    ((select id from branch where slug = 'geleneksel-guresler'), 'salvar-guresi', 'Şalvar Güreşi', 'Shalvar Wrestling');

-- ---------------------------------------------------------------------------
-- Seed: aliases (lowercase; on the branch, or on a sub-branch where sub_branch_id is set)
-- ---------------------------------------------------------------------------

insert into branch_alias (branch_id, sub_branch_id, alias) values
    ((select id from branch where slug = 'taekwondo'), null, 'tekvando'),
    ((select id from branch where slug = 'beyzbol'), (select id from sub_branch where branch_id = (select id from branch where slug = 'beyzbol') and slug = 'beyzbol5'), 'beyzbol 5'),
    ((select id from branch where slug = 'beyzbol'), (select id from sub_branch where branch_id = (select id from branch where slug = 'beyzbol') and slug = 'beyzbol5'), 'baseball5'),
    ((select id from branch where slug = 'geleneksel-guresler'), (select id from sub_branch where branch_id = (select id from branch where slug = 'geleneksel-guresler') and slug = 'yagli-gures'), 'kırkpınar'),
    ((select id from branch where slug = 'bilek-guresi'), null, 'kol güreşi'),
    ((select id from branch where slug = 'halter'), null, 'ağırlık kaldırma');
