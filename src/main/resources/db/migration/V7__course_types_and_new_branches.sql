-- V7: the five main course types (SPORTS, ART, MUSIC, CRAFTS_HOBBIES, EDUCATION), the lesson format, and the seed
-- branches for the four new types. Owner-approved. Spec: docs/12-data-model.md section 5, docs/research/course-types.md.
--
-- branch_category.type is the type of every branch below it (hierarchy: type -> category -> branch -> sub-branch).
-- The 9 existing categories are all sports. course.type repeats the type on the course itself, because a course with a
-- custom branch name (no branch_id) must still be filterable by type. The service must keep course.type equal to the
-- type of the branch's category. course.lesson_format says one-to-one ("özel ders") or group; it applies to every type.
--
-- Existing rows are backfilled through a temporary default that is dropped right after. Ids are never hard-coded:
-- rows are resolved by slug. Aliases are stored lowercase (Turkish spelling), like in V3.

-- ---------------------------------------------------------------------------
-- Schema
-- ---------------------------------------------------------------------------

alter table branch_category add column type varchar(30) not null default 'SPORTS';
alter table branch_category alter column type drop default;
alter table branch_category add constraint ck_branch_category_type
    check (type in ('SPORTS', 'ART', 'MUSIC', 'CRAFTS_HOBBIES', 'EDUCATION'));
create index ix_branch_category_type on branch_category (type);

-- Must equal the type of the course's branch category (the service keeps it in step).
alter table course add column type varchar(30) not null default 'SPORTS';
alter table course alter column type drop default;
alter table course add constraint ck_course_type
    check (type in ('SPORTS', 'ART', 'MUSIC', 'CRAFTS_HOBBIES', 'EDUCATION'));
create index ix_course_type on course (type);

-- ONE_TO_ONE = "özel ders", GROUP = group lesson.
alter table course add column lesson_format varchar(30) not null default 'GROUP';
alter table course alter column lesson_format drop default;
alter table course add constraint ck_course_lesson_format
    check (lesson_format in ('ONE_TO_ONE', 'GROUP'));

-- ---------------------------------------------------------------------------
-- Seed: categories (sort_order restarts at 10 for each type)
-- ---------------------------------------------------------------------------

insert into branch_category (slug, name_tr, name_en, type, sort_order) values
    ('gorsel-sanatlar', 'Görsel Sanatlar', 'Visual Arts', 'ART', 10),
    ('geleneksel-turk-sanatlari', 'Geleneksel Türk Sanatları', 'Traditional Turkish Arts', 'ART', 20),
    ('uc-boyutlu-sanatlar', 'Üç Boyutlu Sanatlar', '3D Arts', 'ART', 30),
    ('sahne-ve-gorsel-medya', 'Sahne ve Görsel Medya', 'Stage & Visual Media', 'ART', 40),
    ('bati-calgilari', 'Batı Çalgıları', 'Western Instruments', 'MUSIC', 10),
    ('turk-ve-dogu-calgilari', 'Türk ve Doğu Çalgıları', 'Turkish & Eastern Instruments', 'MUSIC', 20),
    ('ses-ve-san', 'Ses ve Şan', 'Voice & Singing', 'MUSIC', 30),
    ('muzik-bilgisi', 'Müzik Bilgisi', 'Music Theory & Production', 'MUSIC', 40),
    ('el-isi-ve-hobi', 'El İşi ve Hobi', 'Crafts & Hobbies', 'CRAFTS_HOBBIES', 10),
    ('sinav-hazirlik', 'Sınav Hazırlık', 'Exam Prep', 'EDUCATION', 10),
    ('okul-dersleri', 'Okul Dersleri', 'School Subjects', 'EDUCATION', 20),
    ('yabanci-dil', 'Yabancı Dil', 'Foreign Languages', 'EDUCATION', 30),
    ('bilisim', 'Bilişim', 'Computing', 'EDUCATION', 40);

-- ---------------------------------------------------------------------------
-- Seed: branches
-- ---------------------------------------------------------------------------

insert into branch (category_id, slug, name_tr, name_en, featured) values
    ((select id from branch_category where slug = 'gorsel-sanatlar'), 'resim', 'Resim', 'Painting', true),
    ((select id from branch_category where slug = 'gorsel-sanatlar'), 'cizim-ve-illustrasyon', 'Çizim ve İllüstrasyon', 'Drawing & Illustration', false),
    ((select id from branch_category where slug = 'gorsel-sanatlar'), 'karikatur-ve-cizgi-roman', 'Karikatür ve Çizgi Roman', 'Caricature & Comics', false),
    ((select id from branch_category where slug = 'geleneksel-turk-sanatlari'), 'hat', 'Hat', 'Calligraphy', false),
    ((select id from branch_category where slug = 'geleneksel-turk-sanatlari'), 'ebru', 'Ebru', 'Marbling (Ebru)', false),
    ((select id from branch_category where slug = 'geleneksel-turk-sanatlari'), 'tezhip', 'Tezhip', 'Illumination (Tezhip)', false),
    ((select id from branch_category where slug = 'geleneksel-turk-sanatlari'), 'minyatur', 'Minyatür', 'Miniature', false),
    ((select id from branch_category where slug = 'geleneksel-turk-sanatlari'), 'cini', 'Çini', 'Tile Art (Çini)', false),
    ((select id from branch_category where slug = 'uc-boyutlu-sanatlar'), 'seramik', 'Seramik', 'Ceramics', true),
    ((select id from branch_category where slug = 'uc-boyutlu-sanatlar'), 'heykel', 'Heykel', 'Sculpture', false),
    ((select id from branch_category where slug = 'uc-boyutlu-sanatlar'), 'cam-sanati', 'Cam Sanatı', 'Glass Art', false),
    ((select id from branch_category where slug = 'sahne-ve-gorsel-medya'), 'tiyatro-ve-drama', 'Tiyatro ve Drama', 'Theatre & Drama', false),
    ((select id from branch_category where slug = 'sahne-ve-gorsel-medya'), 'fotografcilik', 'Fotoğrafçılık', 'Photography', false),
    ((select id from branch_category where slug = 'sahne-ve-gorsel-medya'), 'video-ve-kisa-film', 'Video ve Kısa Film', 'Video & Short Film', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'piyano', 'Piyano', 'Piano', true),
    ((select id from branch_category where slug = 'bati-calgilari'), 'keman', 'Keman', 'Violin', true),
    ((select id from branch_category where slug = 'bati-calgilari'), 'viyola', 'Viyola', 'Viola', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'cello', 'Çello', 'Cello', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'kontrbas', 'Kontrbas', 'Double Bass', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'gitar', 'Gitar', 'Guitar', true),
    ((select id from branch_category where slug = 'bati-calgilari'), 'bas-gitar', 'Bas Gitar', 'Bass Guitar', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'flut', 'Flüt', 'Flute', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'klarnet', 'Klarnet', 'Clarinet', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'saksafon', 'Saksafon', 'Saxophone', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'trompet', 'Trompet', 'Trumpet', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'bateri', 'Bateri', 'Drums', false),
    ((select id from branch_category where slug = 'bati-calgilari'), 'arp', 'Arp', 'Harp', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'baglama', 'Bağlama', 'Bağlama', true),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'ud', 'Ud', 'Oud', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'kanun', 'Kanun', 'Kanun', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'ney', 'Ney', 'Ney', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'tanbur', 'Tanbur', 'Tanbur', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'klasik-kemence', 'Klasik Kemençe', 'Classical Kemençe', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'karadeniz-kemencesi', 'Karadeniz Kemençesi', 'Black Sea Kemençe', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'darbuka-ve-ritim', 'Darbuka ve Ritim', 'Darbuka & Percussion', false),
    ((select id from branch_category where slug = 'turk-ve-dogu-calgilari'), 'cumbus', 'Cümbüş', 'Cümbüş', false),
    ((select id from branch_category where slug = 'ses-ve-san'), 'san', 'Şan (Batı / Klasik)', 'Voice (Western / Classical)', false),
    ((select id from branch_category where slug = 'ses-ve-san'), 'turk-sanat-muzigi', 'Türk Sanat Müziği', 'Turkish Classical Music', false),
    ((select id from branch_category where slug = 'ses-ve-san'), 'pop-ve-modern-vokal', 'Pop ve Modern Vokal', 'Pop & Modern Vocal', false),
    ((select id from branch_category where slug = 'ses-ve-san'), 'koro', 'Koro', 'Choir', false),
    ((select id from branch_category where slug = 'muzik-bilgisi'), 'solfej-ve-muzik-teorisi', 'Solfej ve Müzik Teorisi', 'Solfège & Music Theory', false),
    ((select id from branch_category where slug = 'muzik-bilgisi'), 'muzik-produksiyonu-ve-dj', 'Müzik Prodüksiyonu ve DJ', 'Music Production & DJ', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'orgu', 'Örgü', 'Knitting & Crochet', true),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'dikis-ve-moda-tasarimi', 'Dikiş ve Moda Tasarımı', 'Sewing & Fashion Design', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'nakis', 'Nakış', 'Embroidery', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'makrome', 'Makrome', 'Macramé', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'taki-tasarimi', 'Takı Tasarımı', 'Jewelry Design', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'ahsap-ve-oymacilik', 'Ahşap ve Oymacılık', 'Woodwork & Carving', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'deri-isciligi', 'Deri İşçiliği', 'Leatherwork', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'mum-ve-sabun', 'Mum ve Sabun', 'Candle & Soap Making', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'kagit-sanatlari', 'Kağıt Sanatları', 'Paper Arts', false),
    ((select id from branch_category where slug = 'el-isi-ve-hobi'), 'yemek-ve-pastacilik', 'Yemek ve Pastacılık', 'Cooking & Pastry', false),
    ((select id from branch_category where slug = 'sinav-hazirlik'), 'yks', 'YKS', 'YKS (University Entrance Exam)', true),
    ((select id from branch_category where slug = 'sinav-hazirlik'), 'lgs', 'LGS', 'LGS (High School Entrance Exam)', true),
    ((select id from branch_category where slug = 'sinav-hazirlik'), 'kpss', 'KPSS', 'KPSS', false),
    ((select id from branch_category where slug = 'sinav-hazirlik'), 'ales', 'ALES', 'ALES', false),
    ((select id from branch_category where slug = 'sinav-hazirlik'), 'dgs', 'DGS', 'DGS', false),
    ((select id from branch_category where slug = 'sinav-hazirlik'), 'yds-ve-yokdil', 'YDS ve YÖKDİL', 'YDS & YÖKDİL', false),
    ((select id from branch_category where slug = 'sinav-hazirlik'), 'bursluluk-sinavi', 'Bursluluk Sınavı (İOKBS)', 'Scholarship Exam (İOKBS)', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'matematik', 'Matematik', 'Mathematics', true),
    ((select id from branch_category where slug = 'okul-dersleri'), 'fizik', 'Fizik', 'Physics', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'kimya', 'Kimya', 'Chemistry', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'biyoloji', 'Biyoloji', 'Biology', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'fen-bilimleri', 'Fen Bilimleri', 'Science', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'turkce-ve-edebiyat', 'Türkçe ve Edebiyat', 'Turkish & Literature', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'tarih', 'Tarih', 'History', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'cografya', 'Coğrafya', 'Geography', false),
    ((select id from branch_category where slug = 'okul-dersleri'), 'sosyal-bilgiler', 'Sosyal Bilgiler', 'Social Studies', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'ingilizce', 'İngilizce', 'English', true),
    ((select id from branch_category where slug = 'yabanci-dil'), 'almanca', 'Almanca', 'German', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'fransizca', 'Fransızca', 'French', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'ispanyolca', 'İspanyolca', 'Spanish', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'italyanca', 'İtalyanca', 'Italian', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'rusca', 'Rusça', 'Russian', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'arapca', 'Arapça', 'Arabic', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'japonca', 'Japonca', 'Japanese', false),
    ((select id from branch_category where slug = 'yabanci-dil'), 'cince', 'Çince', 'Chinese', false),
    ((select id from branch_category where slug = 'bilisim'), 'kodlama', 'Kodlama', 'Coding', true),
    ((select id from branch_category where slug = 'bilisim'), 'robotik', 'Robotik', 'Robotics', false),
    ((select id from branch_category where slug = 'bilisim'), 'scratch-ve-cocuklar-icin-kodlama', 'Scratch ve Çocuklar için Kodlama', 'Scratch & Coding for Kids', false);

-- ---------------------------------------------------------------------------
-- Seed: sub-branches
-- ---------------------------------------------------------------------------

insert into sub_branch (branch_id, slug, name_tr, name_en) values
    ((select id from branch where slug = 'resim'), 'yagli-boya', 'Yağlı Boya', 'Oil Painting'),
    ((select id from branch where slug = 'resim'), 'akrilik', 'Akrilik', 'Acrylic'),
    ((select id from branch where slug = 'resim'), 'suluboya', 'Suluboya', 'Watercolor'),
    ((select id from branch where slug = 'resim'), 'karakalem', 'Karakalem', 'Charcoal & Pencil'),
    ((select id from branch where slug = 'resim'), 'pastel', 'Pastel', 'Pastel'),
    ((select id from branch where slug = 'seramik'), 'cark', 'Çark', 'Wheel Throwing'),
    ((select id from branch where slug = 'seramik'), 'el-sekillendirme', 'El Şekillendirme', 'Hand Building'),
    ((select id from branch where slug = 'cam-sanati'), 'vitray', 'Vitray', 'Stained Glass'),
    ((select id from branch where slug = 'cam-sanati'), 'fuzyon', 'Füzyon', 'Fusing'),
    ((select id from branch where slug = 'gitar'), 'klasik-gitar', 'Klasik Gitar', 'Classical Guitar'),
    ((select id from branch where slug = 'gitar'), 'akustik-gitar', 'Akustik Gitar', 'Acoustic Guitar'),
    ((select id from branch where slug = 'gitar'), 'elektro-gitar', 'Elektro Gitar', 'Electric Guitar'),
    ((select id from branch where slug = 'baglama'), 'kisa-sap', 'Kısa Sap', 'Short Neck'),
    ((select id from branch where slug = 'baglama'), 'uzun-sap', 'Uzun Sap', 'Long Neck'),
    ((select id from branch where slug = 'orgu'), 'sis', 'Şiş', 'Knitting'),
    ((select id from branch where slug = 'orgu'), 'tig', 'Tığ', 'Crochet'),
    ((select id from branch where slug = 'orgu'), 'amigurumi', 'Amigurumi', 'Amigurumi'),
    ((select id from branch where slug = 'nakis'), 'kanavice', 'Kanaviçe', 'Cross-stitch (Kanaviçe)'),
    ((select id from branch where slug = 'nakis'), 'punch', 'Punch', 'Punch Needle'),
    ((select id from branch where slug = 'kagit-sanatlari'), 'origami', 'Origami', 'Origami'),
    ((select id from branch where slug = 'kagit-sanatlari'), 'quilling', 'Quilling', 'Quilling'),
    ((select id from branch where slug = 'yks'), 'tyt', 'TYT', 'TYT'),
    ((select id from branch where slug = 'yks'), 'ayt', 'AYT', 'AYT');

-- ---------------------------------------------------------------------------
-- Seed: aliases (lowercase; on the branch). "özel ders" is not an alias: it is course.lesson_format.
-- ---------------------------------------------------------------------------

insert into branch_alias (branch_id, sub_branch_id, alias) values
    ((select id from branch where slug = 'lgs'), null, 'teog'),
    ((select id from branch where slug = 'yks'), null, 'üniversite sınavı'),
    ((select id from branch where slug = 'ingilizce'), null, 'ielts'),
    ((select id from branch where slug = 'ingilizce'), null, 'toefl'),
    ((select id from branch where slug = 'baglama'), null, 'saz'),
    ((select id from branch where slug = 'bateri'), null, 'davul'),
    ((select id from branch where slug = 'seramik'), null, 'çömlek'),
    ((select id from branch where slug = 'kodlama'), null, 'yazılım'),
    ((select id from branch where slug = 'kodlama'), null, 'programlama'),
    ((select id from branch where slug = 'tiyatro-ve-drama'), null, 'drama');
