import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Builds the Flyway migration V6 (district centroids) from the GeoNames Turkey dump.
 *
 * <pre>
 * java tools/district-centres/DistrictCentres.java &lt;geonames-dir&gt; &lt;official-districts.tsv&gt; &lt;out.sql&gt; &lt;report.txt&gt;
 * </pre>
 *
 * Pure JDK. The GeoNames files (TR.txt, admin1CodesASCII.txt) are untrusted text: they are only parsed,
 * never executed. See README.md in this folder. Districts that cannot be matched unambiguously are left
 * out of the SQL and listed in the report; no coordinates are invented.
 */
public class DistrictCentres {

    private static final String[] PLATES = {
        "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Amasya", "Ankara", "Antalya", "Artvin", "Aydın", "Balıkesir",
        "Bilecik", "Bingöl", "Bitlis", "Bolu", "Burdur", "Bursa", "Çanakkale", "Çankırı", "Çorum", "Denizli",
        "Diyarbakır", "Edirne", "Elazığ", "Erzincan", "Erzurum", "Eskişehir", "Gaziantep", "Giresun", "Gümüşhane", "Hakkari",
        "Hatay", "Isparta", "Mersin", "İstanbul", "İzmir", "Kars", "Kastamonu", "Kayseri", "Kırklareli", "Kırşehir",
        "Kocaeli", "Konya", "Kütahya", "Malatya", "Manisa", "Kahramanmaraş", "Mardin", "Muğla", "Muş", "Nevşehir",
        "Niğde", "Ordu", "Rize", "Sakarya", "Samsun", "Siirt", "Sinop", "Sivas", "Tekirdağ", "Tokat",
        "Trabzon", "Tunceli", "Şanlıurfa", "Uşak", "Van", "Yozgat", "Zonguldak", "Aksaray", "Bayburt", "Karaman",
        "Kırıkkale", "Batman", "Şırnak", "Bartın", "Ardahan", "Iğdır", "Yalova", "Karabük", "Kilis", "Osmaniye", "Düzce"
    };

    /** Folded alternative province spellings (GeoNames admin1 name, folded) to the official province name. */
    private static final Map<String, String> PROVINCE_ALIASES = Map.of(
        "afyon", "Afyonkarahisar",
        "icel", "Mersin",
        "urfa", "Şanlıurfa",
        "antep", "Gaziantep",
        "maras", "Kahramanmaraş",
        "izmit", "Kocaeli");

    /**
     * Checked spelling variants: "folded province/folded official district" to the folded GeoNames spelling.
     * Şemdinli is spelled "Şemdinni" in GeoNames (8630849); its point is the Şemdinli town centre.
     */
    private static final Map<String, String> DISTRICT_SPELLINGS = Map.of(
        "hakkari/semdinli", "semdinni");

    private static final double MAX_DIST_KM = 150.0;

    record Row(String id, String name, String ascii, List<String> alternates, double lat, double lon, String admin1) {
    }

    record Match(String province, String district, Row row, String how) {
    }

    private final List<String> lines = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            System.err.println("usage: java DistrictCentres.java <geonames-dir> <official-districts.tsv> <out.sql> <report.txt>");
            System.exit(2);
        }
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        System.exit(new DistrictCentres().run(Path.of(args[0]), Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), out));
    }

    private void log(String s) {
        lines.add(s);
    }

    private int run(Path dir, Path officialFile, Path sqlOut, Path reportOut, PrintStream out) throws Exception {
        // ---- our districts
        Map<String, List<String>> official = new LinkedHashMap<>();
        for (String line : Files.readAllLines(officialFile, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] p = line.split("\t");
            official.computeIfAbsent(p[0].trim(), k -> new ArrayList<>()).add(p[1].trim());
        }
        int total = official.values().stream().mapToInt(List::size).sum();
        if (official.size() != 81 || total != 973) {
            return fail(out, reportOut, "official list has " + official.size() + " provinces / " + total + " districts");
        }
        Map<String, String> foldToProvince = new LinkedHashMap<>();
        for (String p : PLATES) {
            foldToProvince.put(fold(p), p);
        }
        for (String p : official.keySet()) {
            if (!foldToProvince.containsKey(fold(p))) {
                return fail(out, reportOut, "province not in plate list: " + p);
            }
        }

        // ---- admin1 code -> province
        Map<String, String> admin1ToProvince = new TreeMap<>();
        Map<String, String> admin1Names = new TreeMap<>();
        List<String> admin1Notes = new ArrayList<>();
        for (String line : Files.readAllLines(dir.resolve("admin1CodesASCII.txt"), StandardCharsets.UTF_8)) {
            String[] p = line.split("\t", -1);
            if (p.length < 2 || !p[0].startsWith("TR.")) {
                continue;
            }
            String code = p[0].substring(3);
            admin1Names.put(code, p[1]);
            String f = foldAdmin1(p[1]);
            String prov = foldToProvince.get(f);
            String how = "exact";
            if (prov == null) {
                prov = PROVINCE_ALIASES.get(f);
                how = "alias";
            }
            if (prov == null && p.length > 2) {
                prov = foldToProvince.get(foldAdmin1(p[2]));
                how = "asciiname";
            }
            if (prov == null) {
                admin1Notes.add("admin1 TR." + code + " '" + p[1] + "' -> NO PROVINCE");
                continue;
            }
            if (!how.equals("exact") || !fold(prov).equals(fold(p[1]))) {
                admin1Notes.add("admin1 TR." + code + " '" + p[1] + "' -> " + prov + " (" + how + ")");
            }
            String prev = admin1ToProvince.put(code, prov);
            if (prev != null) {
                return fail(out, reportOut, "admin1 code " + code + " mapped twice");
            }
        }
        Map<String, List<String>> provinceToCodes = new TreeMap<>();
        admin1ToProvince.forEach((c, p) -> provinceToCodes.computeIfAbsent(p, k -> new ArrayList<>()).add(c));
        List<String> unmappedProvinces = new ArrayList<>();
        for (String p : official.keySet()) {
            if (!provinceToCodes.containsKey(p)) {
                unmappedProvinces.add(p);
            }
        }
        for (var e : provinceToCodes.entrySet()) {
            if (e.getValue().size() > 1) {
                admin1Notes.add("province " + e.getKey() + " has several admin1 codes " + e.getValue());
            }
        }

        // ---- ADM2 rows
        List<Row> adm2 = new ArrayList<>();
        for (String line : Files.readAllLines(dir.resolve("TR.txt"), StandardCharsets.UTF_8)) {
            String[] c = line.split("\t", -1);
            if (c.length < 11 || !c[7].equals("ADM2")) {
                continue;
            }
            List<String> alts = new ArrayList<>();
            for (String a : c[3].split(",")) {
                if (!a.isBlank()) {
                    alts.add(a.trim());
                }
            }
            adm2.add(new Row(c[0], c[1], c[2], alts, Double.parseDouble(c[4]), Double.parseDouble(c[5]), c[10]));
        }

        // rows per province
        Map<String, List<Row>> rowsOf = new LinkedHashMap<>();
        List<Row> noProvince = new ArrayList<>();
        for (Row r : adm2) {
            String prov = admin1ToProvince.get(r.admin1());
            if (prov == null) {
                noProvince.add(r);
            } else {
                rowsOf.computeIfAbsent(prov, k -> new ArrayList<>()).add(r);
            }
        }

        // ---- matching, per province, in three passes
        List<Match> matches = new ArrayList<>();
        Map<String, String> unmatchedReason = new LinkedHashMap<>(); // "Province / District" -> reason
        Set<String> usedRows = new LinkedHashSet<>();
        int exactCount = 0;
        for (var pe : official.entrySet()) {
            String province = pe.getKey();
            List<Row> rows = rowsOf.getOrDefault(province, List.of());
            List<String> pending = new ArrayList<>(pe.getValue());
            for (int pass = 1; pass <= 3 && !pending.isEmpty(); pass++) {
                Map<String, List<Row>> claims = new LinkedHashMap<>();
                Map<Row, List<String>> claimedBy = new LinkedHashMap<>();
                for (String d : pending) {
                    List<Row> cand = new ArrayList<>();
                    for (Row r : rows) {
                        if (!usedRows.contains(r.id()) && candidate(pass, province, d, r)) {
                            cand.add(r);
                        }
                    }
                    if (pass == 3 && cand.size() > 1) {
                        // prefer the rows whose primary name (not an alternate) is the province name
                        List<Row> primary = new ArrayList<>();
                        for (Row r : cand) {
                            if (stripped(r.name()).stream().anyMatch(s -> isProvinceCentreKey(province, s))) {
                                primary.add(r);
                            }
                        }
                        if (primary.size() == 1) {
                            cand = primary;
                        }
                    }
                    claims.put(d, cand);
                    for (Row r : cand) {
                        claimedBy.computeIfAbsent(r, k -> new ArrayList<>()).add(d);
                    }
                }
                List<String> still = new ArrayList<>();
                for (String d : pending) {
                    List<Row> cand = claims.get(d);
                    if (cand.size() == 1 && claimedBy.get(cand.get(0)).size() == 1) {
                        Row r = cand.get(0);
                        String how = pass == 1 ? "exact" : pass == 2 ? "alternate/ascii name" : "province-centre rule";
                        matches.add(new Match(province, d, r, how));
                        usedRows.add(r.id());
                        if (pass == 1) {
                            exactCount++;
                        }
                    } else if (!cand.isEmpty()) {
                        StringBuilder sb = new StringBuilder("ambiguous in pass " + pass + ": ");
                        for (Row r : cand) {
                            sb.append(r.id()).append(" '").append(r.name()).append("' (claimed by ").append(claimedBy.get(r)).append(") ");
                        }
                        unmatchedReason.put(province + " / " + d, sb.toString().trim());
                        // an ambiguous district is not retried in later passes
                    } else {
                        still.add(d);
                    }
                }
                pending = still;
            }
            for (String d : pending) {
                unmatchedReason.putIfAbsent(province + " / " + d, "no GeoNames ADM2 row with this name in the province");
            }
        }

        // ---- sanity: bounding box and distance to the province median
        List<String> flags = new ArrayList<>();
        Map<String, List<Match>> byProv = new LinkedHashMap<>();
        for (Match m : matches) {
            byProv.computeIfAbsent(m.province(), k -> new ArrayList<>()).add(m);
        }
        Set<String> flagged = new LinkedHashSet<>();
        for (Match m : matches) {
            Row r = m.row();
            if (r.lat() < 35.8 || r.lat() > 42.2 || r.lon() < 25.6 || r.lon() > 44.9) {
                flags.add("OUTSIDE BOUNDING BOX: " + m.province() + " / " + m.district() + " (" + r.lat() + ", " + r.lon() + ")");
                flagged.add(m.province() + " / " + m.district());
            }
        }
        for (var e : byProv.entrySet()) {
            List<Match> list = e.getValue();
            if (list.size() < 3) {
                continue;
            }
            for (Match m : list) {
                List<Double> la = new ArrayList<>();
                List<Double> lo = new ArrayList<>();
                for (Match o : list) {
                    if (o != m) {
                        la.add(o.row().lat());
                        lo.add(o.row().lon());
                    }
                }
                double mlat = median(la);
                double mlon = median(lo);
                double km = haversine(m.row().lat(), m.row().lon(), mlat, mlon);
                if (km > MAX_DIST_KM) {
                    flags.add(String.format(Locale.ROOT, "FAR FROM PROVINCE MEDIAN: %s / %s  %.0f km  (%s, %s) median of the others (%.4f, %.4f)  geonames=%s '%s'",
                        m.province(), m.district(), km, m.row().lat(), m.row().lon(), mlat, mlon, m.row().id(), m.row().name()));
                }
            }
        }

        // ---- SQL (all matches except those outside the bounding box; distance flags are report-only)
        List<Match> sqlRows = new ArrayList<>();
        for (Match m : matches) {
            if (!flagged.contains(m.province() + " / " + m.district())) {
                sqlRows.add(m);
            }
        }
        int plateOf = 0;
        Map<String, Integer> plate = new LinkedHashMap<>();
        for (String p : PLATES) {
            plate.put(p, ++plateOf);
        }
        sqlRows.sort((a, b) -> {
            int c = Integer.compare(plate.get(a.province()), plate.get(b.province()));
            return c != 0 ? c : slug(a.district()).compareTo(slug(b.district()));
        });
        Set<String> seenSlug = new LinkedHashSet<>();
        StringBuilder sql = new StringBuilder();
        sql.append("""
            -- V6: district centroids (one representative point per district).
            --
            -- GENERATED FILE. Do not edit by hand: rebuild it with tools/district-centres/DistrictCentres.java (see the README there).
            -- Source: GeoNames, administrative division level 2 (feature code ADM2), https://www.geonames.org/,
            -- licensed under Creative Commons Attribution 4.0 (CC BY 4.0), https://creativecommons.org/licenses/by/4.0/.
            -- The GeoNames point is a representative point, usually the district seat, not a geometric centroid.
            -- Districts that could not be matched to GeoNames unambiguously keep a NULL centroid. Spec: docs/12-data-model.md, section 4.

            """);
        for (Match m : sqlRows) {
            String cs = slug(m.province());
            String ds = slug(m.district());
            if (!seenSlug.add(cs + "/" + ds)) {
                return fail(out, reportOut, "duplicate slug " + cs + "/" + ds);
            }
            sql.append("update district set centroid = public.st_setsrid(public.st_makepoint(")
                .append(String.format(Locale.ROOT, "%.6f", m.row().lon())).append(", ")
                .append(String.format(Locale.ROOT, "%.6f", m.row().lat()))
                .append("), 4326)::public.geography where city_id = (select id from city where slug = '").append(cs)
                .append("') and slug = '").append(ds).append("';\n");
        }
        if (sql.indexOf("${") >= 0) {
            return fail(out, reportOut, "SQL would contain a Flyway placeholder");
        }
        Files.createDirectories(sqlOut.toAbsolutePath().getParent());
        Files.writeString(sqlOut, sql.toString(), StandardCharsets.UTF_8);

        // ---- report
        List<Match> nonExact = new ArrayList<>();
        for (Match m : matches) {
            if (!m.how().equals("exact")) {
                nonExact.add(m);
            }
        }
        List<Row> unused = new ArrayList<>();
        for (Row r : adm2) {
            if (!usedRows.contains(r.id())) {
                unused.add(r);
            }
        }
        List<String> doubleUse = new ArrayList<>();
        Map<String, List<String>> rowToDistricts = new LinkedHashMap<>();
        for (Match m : matches) {
            rowToDistricts.computeIfAbsent(m.row().id(), k -> new ArrayList<>()).add(m.province() + " / " + m.district());
        }
        rowToDistricts.forEach((id, l) -> {
            if (l.size() > 1) {
                doubleUse.add("geonames " + id + " matched by " + l);
            }
        });

        log("GeoNames ADM2 rows: " + adm2.size() + "   our districts: " + total);
        log("Provinces with an admin1 mapping: " + provinceToCodes.size() + " of 81; NOT mapped: " + unmappedProvinces);
        log("ADM2 rows whose admin1 code maps to no province: " + noProvince.size());
        log("Matched: " + matches.size() + " (exact folded name: " + exactCount + ", other: " + nonExact.size() + ")");
        log("Written to SQL: " + sqlRows.size() + "   (matched but outside the bounding box and left out: " + flagged.size() + ")");
        log("Unmatched (no centroid): " + unmatchedReason.size());
        log("GeoNames ADM2 rows unused: " + unused.size());
        log("Districts matched twice: " + doubleUse.size());
        log("");
        log("== admin1 notes (non-trivial mappings) ==");
        admin1Notes.forEach(this::log);
        log("");
        log("== matches that needed an alternate/ascii name or a manual rule (GeoNames name -> our name) ==");
        for (Match m : nonExact) {
            log(m.province() + ": '" + m.row().name() + "' (geonames " + m.row().id() + ") -> '" + m.district() + "'  [" + m.how() + "]");
        }
        log("");
        log("== our districts with NO match (left out of the SQL) ==");
        unmatchedReason.forEach((k, v) -> log(k + "   -- " + v));
        log("");
        log("== GeoNames ADM2 rows not used ==");
        for (Row r : unused) {
            String prov = admin1ToProvince.get(r.admin1());
            log("geonames " + r.id() + " '" + r.name() + "' admin1=" + r.admin1() + " (" + admin1Names.getOrDefault(r.admin1(), "?") + " -> " + prov + ") " + r.lat() + ", " + r.lon());
        }
        log("");
        log("== our districts matched twice ==");
        doubleUse.forEach(this::log);
        log("");
        log("== sanity flags (bounding box lat 35.8-42.2, lon 25.6-44.9; more than " + (int) MAX_DIST_KM + " km from the median of the province's other matched districts) ==");
        flags.forEach(this::log);
        if (flags.isEmpty()) {
            log("(none)");
        }
        Files.createDirectories(reportOut.toAbsolutePath().getParent());
        Files.write(reportOut, lines, StandardCharsets.UTF_8);
        lines.stream().limit(8).forEach(out::println);
        out.println("report: " + reportOut + "  sql: " + sqlOut);
        return 0;
    }

    private int fail(PrintStream out, Path reportOut, String msg) throws Exception {
        log("FAILED: " + msg);
        Files.write(reportOut, lines, StandardCharsets.UTF_8);
        out.println("FAILED: " + msg);
        return 1;
    }

    // ------------------------------------------------------------------ matching helpers

    private static String foldAdmin1(String name) {
        String f = fold(name);
        return f.endsWith("province") ? f.substring(0, f.length() - "province".length()) : f;
    }

    /** Folded names of one GeoNames name with the " İlçesi" / " District" decorations removed; "A / B" gives two names. */
    private static List<String> stripped(String name) {
        List<String> res = new ArrayList<>();
        for (String part : name.split("/")) {
            String f = fold(part);
            if (f.isEmpty()) {
                continue;
            }
            for (String suffix : new String[] {"ilcesi", "district"}) {
                if (f.endsWith(suffix) && f.length() > suffix.length()) {
                    f = f.substring(0, f.length() - suffix.length());
                    break;
                }
            }
            res.add(f);
        }
        return res;
    }

    private static boolean isProvinceCentreKey(String province, String key) {
        String pf = fold(province);
        return key.equals(pf) || key.equals(pf + "merkez");
    }

    private static boolean candidate(int pass, String province, String district, Row r) {
        String df = fold(district);
        switch (pass) {
            case 1:
                return stripped(r.name()).contains(df);
            case 2: {
                if (df.equals("merkez")) {
                    return false;
                }
                if (stripped(r.ascii()).contains(df)) {
                    return true;
                }
                String spelling = DISTRICT_SPELLINGS.get(fold(province) + "/" + df);
                if (spelling != null && stripped(r.name()).contains(spelling)) {
                    return true;
                }
                for (String a : r.alternates()) {
                    if (stripped(a).contains(df)) {
                        return true;
                    }
                }
                return false;
            }
            default: {
                if (!df.equals("merkez")) {
                    return false;
                }
                List<String> keys = new ArrayList<>(stripped(r.name()));
                keys.addAll(stripped(r.ascii()));
                for (String a : r.alternates()) {
                    keys.addAll(stripped(a));
                }
                return keys.stream().anyMatch(k -> isProvinceCentreKey(province, k));
            }
        }
    }

    // ------------------------------------------------------------------ text and geometry helpers

    /** Matching key: lower case, Turkish letters transliterated, only a-z0-9 kept. */
    static String fold(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case 'ç', 'Ç' -> b.append('c');
                case 'ğ', 'Ğ' -> b.append('g');
                case 'ı', 'I', 'İ', 'i', 'î', 'Î' -> b.append('i');
                case 'ö', 'Ö' -> b.append('o');
                case 'ş', 'Ş' -> b.append('s');
                case 'ü', 'Ü', 'û', 'Û' -> b.append('u');
                case 'â', 'Â' -> b.append('a');
                case 'ê', 'Ê' -> b.append('e');
                default -> b.append(Character.toLowerCase(c));
            }
        }
        return b.toString().replaceAll("[^a-z0-9]+", "");
    }

    /** Same slug rule as tools/geo-seed/GeoSeed.java. */
    static String slug(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case 'ç', 'Ç' -> b.append('c');
                case 'ğ', 'Ğ' -> b.append('g');
                case 'ı', 'I', 'İ', 'i', 'î', 'Î' -> b.append('i');
                case 'ö', 'Ö' -> b.append('o');
                case 'ş', 'Ş' -> b.append('s');
                case 'ü', 'Ü', 'û', 'Û' -> b.append('u');
                case 'â', 'Â' -> b.append('a');
                case 'ê', 'Ê' -> b.append('e');
                default -> b.append(Character.toLowerCase(c));
            }
        }
        String r = b.toString().replaceAll("[^a-z0-9\\u0080-\\uffff]+", "-").replaceAll("^-+|-+$", "");
        if (!r.matches("[a-z0-9-]+")) {
            throw new IllegalStateException("slug has non-ASCII characters: " + s);
        }
        return r;
    }

    private static double median(List<Double> v) {
        List<Double> s = new ArrayList<>(v);
        Collections.sort(s);
        int n = s.size();
        return n % 2 == 1 ? s.get(n / 2) : (s.get(n / 2 - 1) + s.get(n / 2)) / 2.0;
    }

    private static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
