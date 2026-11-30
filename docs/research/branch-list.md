# Research: Sport Branch List (draft for discussion)

Draft of the **branch → sub-branch** list that will be seeded into the database. **Not implemented yet** (no code or DB changes). Researched 2026-11-29.

Main audience: families and providers **in Turkey**, so the **Turkish name is the primary name** and follows the official federation spelling. English is secondary.

---

## 1. Principles (proposal)

1. **Turkish first, official spelling.** Use the federations' own names (e.g. **Cimnastik**, not "Jimnastik"; **Eskrim**: Flöre / Epe / Kılıç).
2. **Search aliases.** People type everyday words, so each branch gets aliases: "jimnastik" → Cimnastik, "fitness" / "gym" → Fitness, "PT" → Kişisel Antrenörlük, "reformer" → Pilates / Reformer. This needs a small `branch_alias` table (a model change, decided in the implementation step).
3. **Categories for the UI only.** Branches are grouped (team sports, water sports, martial arts, studio / fitness…) for browsing. They aren't part of the data rules.
4. **Para / adapted** stays a **flag on the course** (decided Q31), not separate branches. Wheelchair basketball = Basketbol + para flag.
5. **Individual providers matter**: yoga, pilates, PT and studio classes get proper branches, not "Other".
6. **"Other" + typed name** stays available for anything missing (decided Q13b).
7. Leave out things that aren't courses for children / adults to join (e-sports, bridge, motor sports, university sports, scouting…) unless you want them.

---

## 2. Official source: federations under the Ministry (GSB)

The Ministry of Youth and Sports lists **63 federations** (checked 2026-11-29). Football (TFF) is autonomous, so it isn't on this list, but it obviously stays.

Atıcılık · Atletizm · Badminton · Basketbol · Bedensel Engelliler · Bilardo · Binicilik · Bisiklet · Bocce Bowling Dart · Boks · Briç · Buz Hokeyi · Buz Pateni · Cimnastik · Curling · Dağcılık · Dans Sporları · Eskrim · ESpor · Geleneksel Atlı Spor Dalları · Geleneksel Güreşler · Geleneksel Spor Dalları · Geleneksel Türk Okçuluk · Gelişmekte Olan Spor Branşları · Golf · Görme Engelliler · Güreş · Halk Oyunları · Halter · Hava Sporları · Hentbol · Herkes İçin Spor · Hokey · İşitme Engelliler · İzcilik · Judo · Kano · Karate · Kayak · Kaykay · Kick Boks · Kürek · Masa Tenisi · Modern Pentatlon · Motosiklet · Muay Thai · Okçuluk · Oryantiring · Otomobil Sporları · Özel Sporcular · Ragbi · Satranç · Sualtı Sporları · Sutopu · Taekwondo · Tenis · Triatlon · Üniversite Sporları · Voleybol · Vücut Geliştirme Fitness · Wushu KungFu · Yelken · Yüzme

Notable findings:
- **Türkiye Cimnastik Federasyonu's statute (Resmi Gazete, 23 Mar 2025)** lists competitive sub-branches: artistik (erkek / kadın), ritmik, trampolin, parkur, aerobik, genel cimnastik, akrobatik, step. It also lists **non-competitive activities under cimnastik: pilates, EMS, crossfit, zumba**. So pilates and similar are officially tied to the gymnastics federation, but for families they're a separate "studio / fitness" world. **Proposal:** keep them as their own branches in our app.
- **Eskrim** has three weapons: **Flöre, Epe, Kılıç**.
- **Disability federations:** Bedensel Engelliler (~20–22 branches, e.g. tekerlekli sandalye basketbol, ampute futbol), Görme Engelliler (~8 branches, e.g. goalball), İşitme Engelliler, Özel Sporcular (~15 branches). These map to our para flag + disability types.
- **Studio offerings in Turkey** (pilates / yoga studios): reformer pilates, mat pilates, hamile pilatesi, yoga, aerial / hamak yoga, hamile yogası, fonksiyonel antrenman, TRX, HIIT, zumba, pole dance, kişisel antrenman.

---

## 3. Draft list

Format: **Branch (TR)** / English: sub-branches (TR / EN). ⭐ = popular for children's courses.

### Takım Sporları / Team sports
- ⭐ **Futbol** / Football: Futbol, Futsal (Salon Futbolu), Plaj Futbolu / Beach Football
- ⭐ **Basketbol** / Basketball: Basketbol, 3x3 Basketbol
- ⭐ **Voleybol** / Volleyball: Salon Voleybolu / Indoor, Plaj Voleybolu / Beach Volleyball
- **Hentbol** / Handball
- **Sutopu** / Water Polo
- **Ragbi** / Rugby
- **Hokey** / Field Hockey (Çim Hokeyi, Salon Hokeyi)
- **Buz Hokeyi** / Ice Hockey

### Raket Sporları / Racket sports
- ⭐ **Tenis** / Tennis
- **Padel** / Padel *(check which federation governs padel in Turkey)*
- **Masa Tenisi** / Table Tennis
- **Badminton** / Badminton

### Su Sporları / Water sports
- ⭐ **Yüzme** / Swimming: Serbest / Freestyle, Sırtüstü / Backstroke, Kurbağalama / Breaststroke, Kelebek / Butterfly, Karışık / Individual Medley, Açık Su Yüzme / Open Water *(decided: sub-branches; the course level (beginner / performance) is a separate field)*
- **Artistik Yüzme** / Artistic Swimming
- **Atlama** / Diving
- **Sualtı Sporları** / Underwater Sports: Serbest Dalış / Freediving, Tüplü Dalış / Scuba, Paletli Yüzme / Finswimming
- **Yelken** / Sailing: Optimist, Laser / ILCA, Rüzgar Sörfü / Windsurf
- **Kano** / Canoe & Kayak
- **Kürek** / Rowing
- **Sörf** / Surfing *(not a GSB federation, but courses exist)*

### Dövüş Sporları / Martial arts & combat
- ⭐ **Judo**
- ⭐ **Karate**: Kata, Kumite
- ⭐ **Taekwondo**: Poomsae, Kyorugi
- **Güreş** / Wrestling: Serbest / Freestyle, Grekoromen / Greco-Roman
- **Boks** / Boxing
- **Kick Boks** / Kickboxing
- **Muay Thai**
- **Wushu Kung Fu**: Taolu, Sanda
- **Aikido**, **Brezilya Jiu-Jitsu** / BJJ *(not separate GSB federations; demand exists)*
- ⭐ **Eskrim** / Fencing: **Flöre** / Foil, **Epe** / Épée, **Kılıç** / Sabre

### Cimnastik ve Dans / Gymnastics & dance
- ⭐ **Cimnastik** / Gymnastics: Artistik Cimnastik / Artistic, Ritmik Cimnastik / Rhythmic, Trampolin / Trampoline, Aerobik Cimnastik / Aerobic, Akrobatik Cimnastik / Acrobatic, Parkur / Parkour, Genel Cimnastik / General
- **Dans** / Dance *(Dans Sporları Federasyonu)*: Latin, Standart (Balo) / Ballroom, Hip Hop, Breaking, Bale / Ballet, Modern Dans / Contemporary, Salsa, Tango
- **Halk Oyunları** / Folk Dance

### Atletizm / Athletics
- **Atletizm** / Athletics: Sprint / Sprint, Orta ve Uzun Mesafe / Middle & long distance, Atlamalar / Jumps, Atmalar / Throws, Kros / Cross-country
- **Koşu** / Running *(running groups, marathon coaching; individual coaches)*
- **Triatlon** / Triathlon

### Kış Sporları / Winter sports
- **Kayak** / Skiing: Alp Disiplini / Alpine, Kayaklı Koşu / Cross-country, Snowboard
- **Buz Pateni** / Ice Skating: Artistik Patinaj / Figure Skating, Sürat Pateni / Speed Skating
- **Curling**

### Fitness ve Stüdyo / Fitness & studio (individual providers)
- ⭐ **Pilates**: **Reformer Pilates**, **Mat Pilates**, Hamile Pilatesi / Prenatal, Klinik Pilates / Clinical (rehab)
- ⭐ **Yoga**: Hatha, Vinyasa, Yin, Aerial (Hamak) Yoga, Hamile Yogası / Prenatal, Çocuk Yogası / Kids Yoga
- ⭐ **Kişisel Antrenörlük** / Personal Training (PT): Birebir / One-to-one, Küçük Grup / Small group, Online
- **Fonksiyonel Antrenman** / Functional Training: TRX, HIIT *(decided: generic name; "crossfit" only as a search alias, since it's a trademark)*
- **Fitness ve Vücut Geliştirme** / Fitness & Bodybuilding
- **Grup Dersleri** / Group classes: Step, Spinning (İç Mekan Bisikleti / Indoor Cycling), Pole Dance
- **Esneme ve Mobilite** / Stretching & Mobility
- *(EMS training: listed under cimnastik's non-competitive activities, but it's a device-based service; leave out or put under Fitness?)*

### Diğer / Other
- **Binicilik** / Equestrian: Engel Atlama / Show Jumping, Terbiye / Dressage
- **Okçuluk** / Archery (+ Geleneksel Türk Okçuluğu / Traditional Turkish Archery)
- **Atıcılık** / Shooting
- **Bisiklet** / Cycling: Yol / Road, Dağ Bisikleti / MTB, BMX
- **Kaykay** / Skateboarding
- **Paten** / Roller skating *(check federation)*
- **Tırmanış** / Climbing: Spor Tırmanış / Sport Climbing, Bouldering *(Dağcılık Federasyonu)*
- **Satranç** / Chess *(mind sport; many children's courses)*
- **Golf**, **Bilardo** / Billiards, **Bowling** / Bowling, **Dart**, **Oryantiring** / Orienteering, **Modern Pentatlon**
- **Hava Sporları** / Air Sports: Yamaç Paraşütü / Paragliding, Paramotor, Planör / Gliding, Model Uçak / Model Aircraft *(added by owner)*
- **İzcilik** / Scouting *(added by owner)*
- **Bocce** *(added by owner)*

---

## 4. Suggested exclusions (confirm)

Not typical "courses to join", or outside our scope: **ESpor**, **Briç** (bridge), **Otomobil Sporları**, **Motosiklet**, **Üniversite Sporları**, **Herkes İçin Spor** (umbrella, not a branch), **Gelişmekte Olan Spor Branşları** (umbrella), **Geleneksel Atlı Spor Dalları / Geleneksel Spor Dalları / Geleneksel Güreşler** (niche; can come via "Other"). *(Hava Sporları, İzcilik and Bocce moved into the list by the owner.)*

## 5. Questions for the owner

**Status:** all decided, and seeded in `V3__branch_categories_aliases_and_seed.sql` (applied to Neon test on 2026-11-29). Motosiklet and Otomobil Sporları stay excluded; EMS is left out.

**Added on 2026-11-30 from the owner's federation list** (`V4__more_branches.sql`): Beyzbol, Softbol, Korfbol, Kriket (Takım Sporları); Pickleball (Raket Sporları); Geleneksel Güreşler (Yağlı Güreş, Aba Güreşi, Karakucak, Kuşak Güreşi, Şalvar Güreşi; moved out of the exclusions) (Dövüş Sporları); Bilek Güreşi, Halter (Diğer). New aliases: tekvando, kırkpınar, kol güreşi, ağırlık kaldırma. *(V4 also added Beyzbol5; the owner dropped it, so `V5__remove_beyzbol5.sql` removes the Beyzbol sub-branches and their aliases.)* Everything else on the owner's list was already seeded (Rugby = Ragbi, Handball = Hentbol, Oryantiring, Geleneksel Türk Okçuluğu as an Okçuluk sub-branch).

| # | Question | Answer (2026-11-29) |
|---|---|---|
| 1 | **Scope:** ~60 branches, or start with ~30? | ✅ **~60 branches**, the full draft list |
| 2 | **Swimming:** sub-branches by stroke, or just "Yüzme"? | ✅ **Sub-branches** |
| 3 | **Fitness group:** Pilates, Yoga and Kişisel Antrenörlük as top-level branches? | ✅ **Yes** |
| 4 | **Trademarks:** generic names, with "CrossFit" / "Zumba" only as search aliases? | ✅ **Fonksiyonel Antrenman** (generic). **No Zumba**: no branch, sub-branch or alias |
| 5 | **Chess:** include? | ✅ **Yes**, Satranç is in |
| 6 | **Search aliases table** (`branch_alias`)? | ✅ **Yes**, add it |
| 7 | **Categories** for browsing: are the groups good? (the 9 `###` headings in section 3) | ✅ **OK as drafted** |
| — | **Exclusions** | ✅ Hava Sporları, İzcilik, Bocce moved into the list |

## Sources
- Federations list (GSB, Spor Hizmetleri Genel Müdürlüğü): https://shgm.gsb.gov.tr/federasyonlar
- Türkiye Cimnastik Federasyonu Ana Statüsü (Resmi Gazete 23.03.2025): https://www.alomaliye.com/2025/03/23/turkiye-cimnastik-federasyonu-ana-statusu/
- Cimnastik 2025–2026 activity report: https://www.tcf.gov.tr/wp-content/uploads/2026/09/cimnastik-2025-2026-donemi-faaliyet-raporu.pdf
- Eskrim (flöre, epe, kılıç): https://kureansiklopedi.com/tr/detay/eskrim-b64ad and https://shgm.gsb.gov.tr/Public/images/SGM/Federasyon/89050MILLI_%20TAKIM_SPORCULARINI_SECME_PROSEDURU.pdf
- Disability federations: https://www.haberturk.com/petrol-ofisi-turkiye-bedensel-engelliler-spor-federasyonuna-sponsor-oldu-3545065-spor, https://www.trthaber.com/haber/spor/spora-engel-yok-444123.html
- Studio class types in Turkey (examples): https://benefitsystems.com.tr/en/facilities/today-sports, https://benefitsystems.com.tr/en/facilities/reformer-coach-studio, https://benefitsystems.com.tr/en/facilities/arsis-pilates-stuedyo/, https://benefitsystems.com.tr/en/facilities/g-studio-pilates
