# geo-seed

Generates the Flyway migration `src/main/resources/db/migration/V2__geography_neighborhood_and_seed.sql`:
the `neighborhood` table, the optional neighbourhood FKs, `city.plate_code`, and the seed data for
81 provinces, 973 districts and about 32,350 neighbourhoods (*mahalle*). Villages (*köy*) are not included. Spec: `docs/12-data-model.md`, section 4.

## What it does

1. Reads the source JSON (`{ "<il>": { "<ilce>": [ "<name>", ... ] } }`) with a small built-in JSON parser. The input is only parsed as text.
2. Restores Turkish spelling. The source lowercased Turkish capitals with a non-Turkish rule:
   a plain `i` was originally `ı` ("Kadiköy" is Kadıköy), and `i` + combining dot U+0307 was originally `i` ("Beşi̇ktaş" is Beşiktaş).
   Then it applies Turkish title case (first letter of each word upper case, `i`/`İ` and `ı`/`I` per Turkish rules).
   The word-initial `I` or `İ` is kept as in the source, which already has it right (Iğdır, Isparta, İstanbul).
3. Keeps only entries that end in "Mahallesi" and stores the name without that suffix ("Caferağa").
   Dropped: plain "Köyü" entries, village sub-places ("Mevkii", "Mezrası", "Yayla Evleri"), blank entries, and the placeholder "Köyün Kendisi".
   Source entries like "Kömür Beldesi, Cumhuriyet Mahallesi" (a mahalle of a belde or village) are kept as "Cumhuriyet",
   or "Cumhuriyet (Kömür)" when the plain name is not unique in the district.
   Small cleanups: a repeated "Mahallesi Mahallesi", the izafet "-İ" to "-i" (Kuva-i Milliye), and missing spaces after "1.", "Dr.", "Prof." etc.
4. Assigns official plate codes 01 to 81 and checks that there are exactly 81 provinces and 973 districts.
5. Compares every province and district with `official-districts.tsv` (the list from
   <https://www.drdatastats.com/turkiye-il-ve-ilceler-listesi/>, 81 il, 973 ilçe). Any difference is printed; the official spelling wins.
   A difference that cannot be paired automatically stops the run.
6. Builds ASCII slugs (lower case, ç→c ğ→g ı→i İ→i ö→o ş→s ü→u, other characters to hyphens), unique per parent.
   Exact duplicates and slug collisions inside a district are dropped and reported.
7. Writes deterministic output: cities by plate code, districts by city and slug, neighbourhoods by district and slug.
   Ids are explicit (city id = plate code) and the identity sequences are reset at the end of the file.

The run prints a report (counts, dropped entries, corrections) and exits non-zero if a check fails.

## Source and licence

`turkiye-il-ilce-mahalle-koy.json` from <https://github.com/ferhat-mousavi/turkiye-il-ilce-mahalle-koy> (MIT),
derived from <https://github.com/melihkorkmaz/il-ilce-mahalle-geolocation-rest-api> (MIT). Attribution is in `NOTICE` at the repo root.
Do not use the other file in that repository (`il-ilce-mahalle.json`): it is missing İstanbul.
The source data is not committed; download it and pass its path.

## Run

Java 21, no libraries. From the repo root:

```
java tools/geo-seed/GeoSeed.java <path/to/il-ilce-mahalle-koy.json> src/main/resources/db/migration/V2__geography_neighborhood_and_seed.sql
```

Optional third argument: another official list (tab-separated `il<TAB>ilçe`). Default: `tools/geo-seed/official-districts.tsv`.
On Windows, add `-Dfile.encoding=UTF-8` (and `-Dstdout.encoding=UTF-8` to read the report in a console).

Rerunning with the same input gives a byte-identical file. **Never edit V2 after it has been applied anywhere:**
Flyway checks its checksum. A data update goes into a new migration (V3, ...).
