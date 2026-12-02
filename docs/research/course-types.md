# Course types and the new branch list

Owner-approved. The platform has **5 main course types**. Hierarchy: **type → category → branch → sub-branch**. Implemented in migration `V7__course_types_and_new_branches.sql`; spec in [../12-data-model.md](../12-data-model.md), section 5.

## The 5 types

| Enum `CourseType` | Turkish label | English |
|---|---|---|
| `SPORTS` | Spor | Sports |
| `ART` | Sanat | Art |
| `MUSIC` | Müzik | Music |
| `CRAFTS_HOBBIES` | El İşi & Hobi | Crafts & Hobbies |
| `EDUCATION` | Eğitim | Education |

- `branch_category.type` holds the type of its branches. The 9 existing categories (V3) are all `SPORTS`.
- `course.type` repeats it, so a course with a custom branch name and no `branch_id` is still filterable by type. The service must keep it equal to the branch's category type.

## Lesson format

`course.lesson_format` (enum `LessonFormat`): `ONE_TO_ONE` (Birebir, "özel ders") or `GROUP` (Grup). It applies to every type. "Özel ders" is therefore **not** a search alias.

## Seed list (V7)

Names are Turkish / English. Star = featured.

### ART (Sanat)
- **Görsel Sanatlar / Visual Arts**: Resim ★ (Yağlı Boya, Akrilik, Suluboya, Karakalem, Pastel), Çizim ve İllüstrasyon, Karikatür ve Çizgi Roman
- **Geleneksel Türk Sanatları / Traditional Turkish Arts**: Hat, Ebru, Tezhip, Minyatür, Çini
- **Üç Boyutlu Sanatlar / 3D Arts**: Seramik ★ (Çark, El Şekillendirme), Heykel, Cam Sanatı (Vitray, Füzyon)
- **Sahne ve Görsel Medya / Stage & Visual Media**: Tiyatro ve Drama, Fotoğrafçılık, Video ve Kısa Film

### MUSIC (Müzik)
- **Batı Çalgıları / Western Instruments**: Piyano ★, Keman ★, Viyola, Çello, Kontrbas, Gitar ★ (Klasik Gitar, Akustik Gitar, Elektro Gitar), Bas Gitar, Flüt, Klarnet, Saksafon, Trompet, Bateri, Arp
- **Türk ve Doğu Çalgıları / Turkish & Eastern Instruments**: Bağlama ★ (Kısa Sap, Uzun Sap), Ud, Kanun, Ney, Tanbur, Klasik Kemençe, Karadeniz Kemençesi, Darbuka ve Ritim, Cümbüş
- **Ses ve Şan / Voice & Singing**: Şan (Batı / Klasik), Türk Sanat Müziği, Pop ve Modern Vokal, Koro
- **Müzik Bilgisi / Music Theory & Production**: Solfej ve Müzik Teorisi, Müzik Prodüksiyonu ve DJ

### CRAFTS_HOBBIES (El İşi & Hobi)
- **El İşi ve Hobi / Crafts & Hobbies**: Örgü ★ (Şiş, Tığ, Amigurumi), Dikiş ve Moda Tasarımı, Nakış (Kanaviçe, Punch), Makrome, Takı Tasarımı, Ahşap ve Oymacılık, Deri İşçiliği, Mum ve Sabun, Kağıt Sanatları (Origami, Quilling), Yemek ve Pastacılık

### EDUCATION (Eğitim)
- **Sınav Hazırlık / Exam Prep**: YKS ★ (TYT, AYT), LGS ★, KPSS, ALES, DGS, YDS ve YÖKDİL, Bursluluk Sınavı (İOKBS)
- **Okul Dersleri / School Subjects**: Matematik ★, Fizik, Kimya, Biyoloji, Fen Bilimleri, Türkçe ve Edebiyat, Tarih, Coğrafya, Sosyal Bilgiler
- **Yabancı Dil / Foreign Languages**: İngilizce ★, Almanca, Fransızca, İspanyolca, İtalyanca, Rusça, Arapça, Japonca, Çince
- **Bilişim / Computing**: Kodlama ★, Robotik, Scratch ve Çocuklar için Kodlama

### Aliases added
teog → LGS; üniversite sınavı → YKS; ielts, toefl → İngilizce; saz → Bağlama; davul → Bateri; çömlek → Seramik; yazılım, programlama → Kodlama; drama → Tiyatro ve Drama.

### Totals after V7
| | Before | Added | Now |
|---|---|---|---|
| Categories | 9 | 13 | 22 |
| Branches | 72 | 80 | 152 |
| Sub-branches | 93 | 23 | 116 |
| Aliases | 73 | 10 | 83 |

## Decisions

- **Dance, Ballet and Chess stay in SPORTS** (no change to the V3 seed).
- **TEOG is an alias of LGS** (the old exam name people still search for).
- Slugs are ASCII-folded and lowercase; no new branch slug collides with an existing one.

## Open: rules for the non-sport types

Several course fields were designed for sports: height / weight limits, health warnings, health report required, tryout, equipment, disability approach. Whether they apply to ART, MUSIC, CRAFTS_HOBBIES and EDUCATION (hidden, optional or required) is **to be discussed later**. Until then the sport-specific health report fields are understood to apply only to `SPORTS`; this is not enforced yet.
