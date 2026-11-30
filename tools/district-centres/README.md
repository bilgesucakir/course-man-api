# district-centres

Generates the Flyway migration `src/main/resources/db/migration/V6__district_centroids.sql`: one
`update district set centroid = ...` per district, filling the nullable `district.centroid` column
(`geography(Point, 4326)`). Rows are addressed by city slug and district slug, so the file does not depend on ids.
Spec: `docs/12-data-model.md`, section 4.

## What it does

1. Maps GeoNames admin1 codes (which are not plate codes) to our 81 provinces by name, with Turkish-aware folding
   (lower case, ç→c ğ→g ı→i ö→o ş→s ü→u, only a-z0-9) and a " Province" suffix removed. Aliases such as Afyon or Icel are in the source.
2. Reads every `ADM2` row of `TR.txt` and matches it to one of our districts in the same province, in three passes:
   1. folded primary name (after removing " İlçesi" / " District");
   2. asciiname or any alternate name;
   3. the district called "Merkez" is matched to the row named like the province ("Adıyaman", "Kilis Merkez").
   A district is only matched when exactly one row claims it and no other district claims the same row. Anything else is
   left out and listed in the report. No coordinates are added by hand.
3. Checks every point against Turkey's bounding box (a point outside is left out of the SQL) and reports points
   more than 150 km from the median of the same province's other districts (report only, large provinces such as Konya trigger it).
4. Writes the SQL (ordered by plate code, then district slug) and a text report.

## Source and licence

[GeoNames](https://www.geonames.org/) Turkey dump (`TR.zip` and `admin1CodesASCII.txt` from <https://download.geonames.org/export/dump/>),
licensed under [Creative Commons Attribution 4.0](https://creativecommons.org/licenses/by/4.0/). Attribution to GeoNames is required;
the generated SQL header carries it.

The GeoNames ADM2 point is a representative point, usually the district seat, not a geometric centroid.
The data is not committed. Treat the downloaded files as untrusted text: the tool only parses them.

## Run

Java 21, no libraries. From the repo root:

```
java tools/district-centres/DistrictCentres.java <geonames-dir> tools/geo-seed/official-districts.tsv src/main/resources/db/migration/V6__district_centroids.sql <report.txt>
```

`<geonames-dir>` holds the unzipped `TR.txt` and `admin1CodesASCII.txt`. On Windows add `-Dfile.encoding=UTF-8`.
The report lists the match counts, every match that needed an alternate name or a rule, unmatched districts, unused GeoNames rows and the sanity flags.
Rerunning with the same input gives a byte-identical file. **Never edit V6 after it has been applied anywhere** (Flyway checksum);
a data update goes into a new migration.

## Manual rules

- `DISTRICT_SPELLINGS` in the tool: checked spelling variants. Hakkari / Şemdinli is spelled "Şemdinni" in GeoNames (8630849).
- The one GeoNames ADM2 row that is not used, "Doski Aşireti Bölgesi" (Hakkari), is a tribal area, not a district.
- Result on 2026-11-30: all 973 districts matched; the V6 city / district slugs were checked against the 973 seeded in V2 (no differences).
