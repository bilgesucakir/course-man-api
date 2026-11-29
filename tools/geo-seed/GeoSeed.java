import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Builds the Flyway migration V2 (geography schema + seed data) from the
 * ferhat-mousavi/turkiye-il-ilce-mahalle-koy JSON file.
 *
 * <pre>
 * java tools/geo-seed/GeoSeed.java &lt;input.json&gt; &lt;output.sql&gt; [official-districts.tsv]
 * </pre>
 *
 * Pure JDK, no libraries. See README.md in this folder. The input is treated as untrusted
 * text: it is only parsed and string-processed, never executed.
 * The report is printed to standard output; the process exits with a non-zero code when
 * a validation fails.
 */
public class GeoSeed {

    private static final char DOT_ABOVE = '̇';
    private static final int NEIGHBORHOOD_BATCH = 1000;
    private static final int DISTRICT_BATCH = 500;

    /** Official plate codes 01-81 (index = code - 1). */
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

    /**
     * Word-level corrections applied after the automatic rule, for the few words the rule cannot
     * decide (word-initial I versus İ). Keys and values are the final spelling. Every use is reported.
     */
    private static final Map<String, String> WORD_OVERRIDES = Map.of(
        "Incesu", "İncesu"
    );

    private static final Pattern ABBREVIATION_DOT = Pattern.compile("(?<![\\p{L}\\p{N}])(\\p{N}+|\\p{L})\\.(?=[\\p{L}\\p{N}])");
    /** "Kuva-İ Milliye" must be "Kuva-i Milliye": the lone -i after a hyphen is the Persian izafet, lower case. */
    private static final Pattern IZAFET = Pattern.compile("(?<=\\p{L})-İ(?= |$)");
    private static final Pattern TITLE_DOT = Pattern.compile("(?<!\\p{L})(Dr|Prof|Org|Mrş|Şht|Üstğm|Mah)\\.(?=\\p{L})");
    private static final Pattern COMMA_NO_SPACE = Pattern.compile(",(?=\\S)");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s{2,}");

    private final List<String> report = new ArrayList<>();
    private final Map<String, Integer> overrideUse = new TreeMap<>();
    private final Set<String> midWordUpper = new TreeSet<>();
    private int orphanDots;
    private int spacingFixes;

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: java GeoSeed.java <input.json> <output.sql> [official-districts.tsv]");
            System.exit(2);
        }
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        Path official = args.length > 2 ? Path.of(args[2]) : Path.of("tools/geo-seed/official-districts.tsv");
        int code = new GeoSeed().run(Path.of(args[0]), Path.of(args[1]), official, out);
        System.exit(code);
    }

    // ------------------------------------------------------------------ main flow

    private int run(Path input, Path output, Path officialFile, PrintStream out) throws Exception {
        Object root = new Json(Files.readString(input, StandardCharsets.UTF_8)).parseDocument();
        Map<String, Object> provinces = asObject(root);

        // 1. fix spelling of province / district names, collect the raw entries
        Map<String, Map<String, List<String>>> data = new LinkedHashMap<>(); // fixed il -> fixed ilce -> raw entries
        int rawProvinces = 0, rawDistricts = 0, rawEntries = 0;
        for (var pe : provinces.entrySet()) {
            rawProvinces++;
            String il = normalize(pe.getKey());
            Map<String, List<String>> districts = data.computeIfAbsent(il, k -> new LinkedHashMap<>());
            for (var de : asObject(pe.getValue()).entrySet()) {
                rawDistricts++;
                String ilce = normalize(de.getKey());
                List<String> list = districts.computeIfAbsent(ilce, k -> new ArrayList<>());
                for (Object o : asArray(de.getValue())) {
                    if (!(o instanceof String s)) {
                        throw new IllegalStateException("non-string entry in " + il + "/" + ilce);
                    }
                    rawEntries++;
                    list.add(s);
                }
            }
        }
        report.add("INPUT: " + rawProvinces + " provinces, " + rawDistricts + " districts, " + rawEntries + " entries");
        if (rawProvinces != 81 || rawDistricts != 973) {
            return fail(out, "expected 81 provinces / 973 districts");
        }

        // 2. provinces -> plate codes
        Map<String, Integer> plateOf = new LinkedHashMap<>();
        Map<String, String> cityFinalName = new LinkedHashMap<>(); // fixed source name -> official name
        Map<String, String> foldToOfficialCity = new LinkedHashMap<>();
        for (String p : PLATES) {
            foldToOfficialCity.put(fold(p), p);
        }
        for (String il : data.keySet()) {
            String off = foldToOfficialCity.get(fold(il));
            if (off == null) {
                return fail(out, "province not in the plate list: " + il);
            }
            if (!off.equals(il)) {
                report.add("PROVINCE spelling: source(fixed)=" + il + "  official=" + off + "  -> using official");
            }
            if (cityFinalName.put(il, off) != null) {
                return fail(out, "duplicate province " + il);
            }
        }
        for (int i = 0; i < PLATES.length; i++) {
            plateOf.put(PLATES[i], i + 1);
        }
        if (new LinkedHashSet<>(cityFinalName.values()).size() != 81) {
            return fail(out, "province set is not exactly the 81 official provinces");
        }

        // 3. districts: compare with the official list
        Map<String, Set<String>> official = readOfficial(officialFile);
        Map<String, Map<String, List<String>>> byCity = new TreeMap<>(); // official il -> final ilce -> raw entries
        for (var ce : data.entrySet()) {
            String cityName = cityFinalName.get(ce.getKey());
            Map<String, List<String>> target = byCity.computeIfAbsent(cityName, k -> new LinkedHashMap<>());
            Set<String> offDistricts = official == null ? null : official.get(cityName);
            if (official != null && offDistricts == null) {
                return fail(out, "province missing in official list: " + cityName);
            }
            Map<String, String> pending = new LinkedHashMap<>(); // source name -> chosen name (unmatched)
            Set<String> matchedOfficial = new LinkedHashSet<>();
            Map<String, List<String>> unmatched = new LinkedHashMap<>();
            for (var de : ce.getValue().entrySet()) {
                String src = de.getKey();
                String chosen = src;
                if (offDistricts != null) {
                    if (offDistricts.contains(src)) {
                        matchedOfficial.add(src);
                    } else {
                        String byFold = null;
                        for (String o : offDistricts) {
                            if (fold(o).equals(fold(src)) && !matchedOfficial.contains(o)) {
                                byFold = o;
                                break;
                            }
                        }
                        if (byFold != null) {
                            report.add("DISTRICT spelling: " + cityName + " / source(fixed)=" + src + "  official=" + byFold + "  -> using official");
                            matchedOfficial.add(byFold);
                            chosen = byFold;
                        } else {
                            unmatched.put(src, de.getValue());
                            continue;
                        }
                    }
                }
                if (target.put(chosen, de.getValue()) != null) {
                    return fail(out, "two source districts map to " + cityName + " / " + chosen);
                }
            }
            if (!unmatched.isEmpty()) {
                List<String> leftOfficial = new ArrayList<>(new TreeSet<>(offDistricts));
                leftOfficial.removeAll(matchedOfficial);
                if (unmatched.size() == 1 && leftOfficial.size() == 1) {
                    String src = unmatched.keySet().iterator().next();
                    report.add("DISTRICT different name: " + cityName + " / source(fixed)=" + src + "  official=" + leftOfficial.get(0) + "  -> using official (paired as the only leftover)");
                    target.put(leftOfficial.get(0), unmatched.get(src));
                    matchedOfficial.add(leftOfficial.get(0));
                } else {
                    return fail(out, "unresolvable district mismatch in " + cityName + ": source-only=" + unmatched.keySet() + " official-only=" + leftOfficial);
                }
            }
            if (offDistricts != null && !matchedOfficial.equals(offDistricts)) {
                return fail(out, "district set differs from official in " + cityName);
            }
        }
        int districtTotal = byCity.values().stream().mapToInt(Map::size).sum();
        if (byCity.size() != 81 || districtTotal != 973) {
            return fail(out, "after matching: " + byCity.size() + " provinces / " + districtTotal + " districts");
        }
        report.add(official == null
            ? "OFFICIAL CHECK: skipped (no official list file found)"
            : "OFFICIAL CHECK: all 81 provinces and 973 districts match the official list (see PROVINCE / DISTRICT lines above for any spelling corrections; none printed means 0 mismatches)");

        // 4. neighborhoods
        Map<String, Integer> dropped = new TreeMap<>();
        Map<String, List<String>> droppedExamples = new TreeMap<>();
        int koy = 0, mahalleKept = 0, duplicates = 0, slugCollisions = 0, emptyNames = 0;
        List<String> duplicateLog = new ArrayList<>();
        List<String> villageMahalle = new ArrayList<>();
        List<String> qualifiedBelde = new ArrayList<>();
        int beldeUnqualified = 0, villageKept = 0;
        List<String> doubleSuffix = new ArrayList<>();
        List<String> izafetFixes = new ArrayList<>();
        List<String> collisionLog = new ArrayList<>();
        Map<String, Integer> iWords = new TreeMap<>();

        List<CityRow> cities = new ArrayList<>();
        for (var ce : byCity.entrySet()) {
            CityRow city = new CityRow(plateOf.get(ce.getKey()), ce.getKey(), slug(ce.getKey()));
            cities.add(city);
            for (var de : ce.getValue().entrySet()) {
                DistrictRow district = new DistrictRow(de.getKey(), slug(de.getKey()));
                city.districts.add(district);
                List<String[]> candidates = new ArrayList<>(); // {plain name, belde qualifier or null}
                for (String raw : de.getValue()) {
                    if (raw.isBlank()) {
                        emptyNames++;
                        continue;
                    }
                    String full = normalize(raw);
                    if (full.endsWith(" Mahallesi")) {
                        String body = full.substring(0, full.length() - " Mahallesi".length()).trim();
                        String qualifier = null;
                        int comma = body.indexOf(", ");
                        if (comma > 0) {
                            String prefix = body.substring(0, comma);
                            if (prefix.endsWith(" Beldesi")) {
                                qualifier = prefix.substring(0, prefix.length() - " Beldesi".length()).trim();
                                body = body.substring(comma + 2).trim();
                            } else if (prefix.endsWith(" Köyü")) {
                                // A mahalle that the source files under a village. Kept like a belde mahalle, except
                                // the meaningless placeholder "Köyün Kendisi" ("the village itself").
                                String rest = body.substring(comma + 2).trim();
                                if (rest.equals("Köyün Kendisi")) {
                                    villageMahalle.add(cityOf(city) + " / " + district.name + " / " + raw + "  => " + full);
                                    continue;
                                }
                                qualifier = prefix.substring(0, prefix.length() - " Köyü".length()).trim();
                                body = rest;
                                villageKept++;
                            } else {
                                return fail(out, "unknown prefix before comma: " + full);
                            }
                        }
                        while (body.endsWith(" Mahallesi")) {
                            body = body.substring(0, body.length() - " Mahallesi".length()).trim();
                            doubleSuffix.add(cityOf(city) + " / " + district.name + " / " + full);
                        }
                        String izafet = IZAFET.matcher(body).replaceAll("-i");
                        if (!izafet.equals(body)) {
                            izafetFixes.add(body + " -> " + izafet);
                            body = izafet;
                        }
                        body = applyWordOverrides(body);
                        if (body.isEmpty()) {
                            emptyNames++;
                            continue;
                        }
                        candidates.add(new String[] {body, qualifier});
                    } else if (full.endsWith(" Köyü")) {
                        koy++;
                    } else {
                        String last = full.contains(" ") ? full.substring(full.lastIndexOf(' ') + 1) : full;
                        dropped.merge(last, 1, Integer::sum);
                        droppedExamples.computeIfAbsent(last, k -> new ArrayList<>());
                        if (droppedExamples.get(last).size() < 5) {
                            droppedExamples.get(last).add(cityOf(city) + " / " + district.name + " / " + raw);
                        }
                    }
                }
                // Mahalle of a belde: plain name, but "Name (Belde)" when the plain name is not unique in the district.
                Map<String, Integer> plainCount = new LinkedHashMap<>();
                for (String[] c : candidates) {
                    plainCount.merge(slug(c[0]), 1, Integer::sum);
                }
                Set<String> seenNames = new LinkedHashSet<>();
                Map<String, String> slugToName = new LinkedHashMap<>();
                for (String[] c : candidates) {
                    String name = c[0];
                    if (c[1] != null && plainCount.get(slug(name)) > 1) {
                        name = name + " (" + c[1] + ")";
                        qualifiedBelde.add(cityOf(city) + " / " + district.name + " / " + name);
                    } else if (c[1] != null) {
                        beldeUnqualified++;
                    }
                    if (name.length() > 150) {
                        return fail(out, "name longer than 150: " + name);
                    }
                    if (!seenNames.add(name)) {
                        duplicates++;
                        duplicateLog.add(cityOf(city) + " / " + district.name + " / " + name);
                        continue;
                    }
                    String sl = slug(name);
                    if (sl.isEmpty()) {
                        return fail(out, "empty slug for: " + name);
                    }
                    String prev = slugToName.putIfAbsent(sl, name);
                    if (prev != null) {
                        slugCollisions++;
                        collisionLog.add(cityOf(city) + " / " + district.name + " / kept '" + prev + "', dropped '" + name + "' (slug " + sl + ")");
                        continue;
                    }
                    district.neighborhoods.add(new Neighborhood(name, sl));
                    mahalleKept++;
                    for (String w : name.split("[ (),./-]+")) {
                        if (!w.isEmpty() && w.charAt(0) == 'I') {
                            iWords.merge(w, 1, Integer::sum);
                        }
                    }
                }
                district.neighborhoods.sort(Comparator.comparing((Neighborhood n) -> n.slug).thenComparing(n -> n.name));
            }
            city.districts.sort(Comparator.comparing((DistrictRow d) -> d.slug).thenComparing(d -> d.name));
        }
        cities.sort(Comparator.comparingInt(c -> c.plate));

        int othersDropped = dropped.values().stream().mapToInt(Integer::intValue).sum();
        int vm = villageMahalle.size();
        report.add("ENTRIES: " + rawEntries + " total = " + mahalleKept + " mahalle kept + " + koy + " plain Köyü dropped + "
            + othersDropped + " village sub-entries dropped (Mevkii / Mezrası / Yayla Evleri / other) + " + vm + " mahalle-of-a-village dropped + "
            + duplicates + " exact duplicates dropped + " + slugCollisions + " slug collisions dropped + " + emptyNames + " empty/blank");
        if (rawEntries != mahalleKept + koy + othersDropped + vm + duplicates + slugCollisions + emptyNames) {
            return fail(out, "entry accounting does not add up");
        }
        report.add("MAHALLE OF A BELDE (\"X Beldesi, Y Mahallesi\") or of a village (\"X Köyü, Y Mahallesi\", " + villageKept + " of them) kept: "
            + (beldeUnqualified + qualifiedBelde.size()) + " in total; " + qualifiedBelde.size()
            + " got a \"(X)\" suffix because the plain name was not unique in the district (first 15 below)");
        qualifiedBelde.stream().limit(15).forEach(s -> report.add("  qualified: " + s));
        report.add("MAHALLE OF A VILLAGE dropped (placeholder \"Köyün Kendisi\"): " + vm);
        villageMahalle.forEach(s -> report.add("  village-mahalle: " + s));
        for (var e : dropped.entrySet()) {
            report.add("DROPPED (neither Mahallesi nor Köyü), last word '" + e.getKey() + "': " + e.getValue() + "  e.g. " + droppedExamples.get(e.getKey()));
        }
        report.add("DOUBLE \"Mahallesi\" suffix (source repeats it; stripped fully): " + doubleSuffix.size());
        doubleSuffix.forEach(s -> report.add("  double suffix: " + s));
        report.add("IZAFET \"-İ\" -> \"-i\": " + izafetFixes.size() + " " + izafetFixes);
        report.add("DUPLICATES dropped (exact same name in one district): " + duplicates);
        duplicateLog.forEach(s -> report.add("  dup: " + s));
        report.add("SLUG COLLISIONS (different names, same slug in one district, first kept): " + slugCollisions);
        collisionLog.forEach(s -> report.add("  collision: " + s));
        report.add("ORPHAN combining dots removed (not after an i): " + orphanDots);
        report.add("SPACING fixes (\"A.Name\" -> \"A. Name\", \",x\" -> \", x\"): " + spacingFixes);
        report.add("MID-WORD UPPERCASE letters lowercased in these source words: " + midWordUpper.size() + " distinct " + firstN(midWordUpper, 40));
        report.add("WORD OVERRIDES used: " + overrideUse);
        report.add("WORD-INITIAL 'I' words in kept mahalle names (check I vs İ by hand): " + iWords);

        // 5. write the migration
        String sql = buildSql(cities);
        if (sql.contains("${")) {
            return fail(out, "output would contain a Flyway placeholder");
        }
        Files.createDirectories(output.toAbsolutePath().getParent());
        Files.writeString(output, sql, StandardCharsets.UTF_8);

        int nd = cities.stream().mapToInt(c -> c.districts.size()).sum();
        int nn = cities.stream().flatMap(c -> c.districts.stream()).mapToInt(d -> d.neighborhoods.size()).sum();
        report.add("OUTPUT: " + output + "  city=" + cities.size() + " district=" + nd + " neighborhood=" + nn + " bytes=" + sql.getBytes(StandardCharsets.UTF_8).length);
        List<String> noMahalle = new ArrayList<>();
        for (CityRow c : cities) {
            for (DistrictRow d : c.districts) {
                if (d.neighborhoods.isEmpty()) {
                    noMahalle.add(c.name + " / " + d.name);
                }
            }
        }
        report.add("DISTRICTS with no mahalle: " + noMahalle.size() + " " + noMahalle);
        report.forEach(out::println);
        return 0;
    }

    private static String cityOf(CityRow c) {
        return c.name;
    }

    private int fail(PrintStream out, String message) {
        report.forEach(out::println);
        out.println("FAILED: " + message);
        return 1;
    }

    private static String firstN(Set<String> set, int n) {
        return set.stream().limit(n).toList().toString();
    }

    // ------------------------------------------------------------------ spelling

    /**
     * Restores Turkish i/ı, then applies Turkish title case.
     * <ul>
     *   <li>plain i (not followed by U+0307) was originally ı</li>
     *   <li>i followed by U+0307 was originally i</li>
     *   <li>first letter of every word upper case (i to İ, ı to I), all other letters lower case (I to ı, İ to i)</li>
     * </ul>
     * The case of the first letter is kept as in the source (it is already İ or I there).
     */
    String normalize(String source) {
        String s = Normalizer.normalize(source, Normalizer.Form.NFC);
        // NFC turns "i" + U+0307 into nothing special, and "İ" stays as is; but keep the explicit rule below.
        StringBuilder restored = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean dotNext = i + 1 < s.length() && s.charAt(i + 1) == DOT_ABOVE;
            if (c == 'i') {
                if (dotNext) {
                    restored.append('i');
                    i++;
                } else {
                    restored.append('ı');
                }
            } else if (c == 'I' && dotNext) {
                restored.append('İ');
                i++;
            } else if (c == DOT_ABOVE) {
                orphanDots++;
            } else {
                restored.append(c);
            }
        }
        StringBuilder result = new StringBuilder();
        boolean wordStart = true;
        boolean upperInside = false;
        for (int i = 0; i < restored.length(); i++) {
            char c = restored.charAt(i);
            if (Character.isLetter(c)) {
                if (wordStart) {
                    result.append(upperTr(c));
                } else {
                    if (Character.isUpperCase(c)) {
                        upperInside = true;
                    }
                    result.append(lowerTr(c));
                }
                wordStart = false;
            } else {
                result.append(c);
                wordStart = c != '\'' && c != '’';
            }
        }
        if (upperInside) {
            midWordUpper.add(source);
        }
        String text = result.toString().trim();
        String before = text;
        text = ABBREVIATION_DOT.matcher(text).replaceAll("$1. ");
        text = TITLE_DOT.matcher(text).replaceAll("$1. ");
        text = COMMA_NO_SPACE.matcher(text).replaceAll(", ");
        text = MULTI_SPACE.matcher(text).replaceAll(" ");
        if (!text.equals(before.replaceAll("\\s{2,}", " "))) {
            spacingFixes++;
        }
        return text;
    }

    private String applyWordOverrides(String name) {
        String[] parts = name.split(" ", -1);
        for (int i = 0; i < parts.length; i++) {
            String repl = WORD_OVERRIDES.get(parts[i]);
            if (repl != null) {
                overrideUse.merge(parts[i] + "->" + repl, 1, Integer::sum);
                parts[i] = repl;
            }
        }
        return String.join(" ", parts);
    }

    private static char upperTr(char c) {
        return switch (c) {
            case 'i' -> 'İ';
            case 'ı' -> 'I';
            default -> Character.toUpperCase(c);
        };
    }

    private static char lowerTr(char c) {
        return switch (c) {
            case 'I' -> 'ı';
            case 'İ' -> 'i';
            default -> Character.toLowerCase(c);
        };
    }

    /** ASCII key used for matching only (not for slugs): lower case, Turkish letters transliterated, only a-z0-9. */
    static String fold(String s) {
        return slugRaw(s).replace("-", "");
    }

    static String slug(String s) {
        String r = slugRaw(s);
        if (!r.matches("[a-z0-9-]*")) {
            throw new IllegalStateException("slug has non-ASCII characters: " + s);
        }
        return r;
    }

    private static String slugRaw(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case 'ç', 'Ç' -> b.append('c');
                case 'ğ', 'Ğ' -> b.append('g');
                case 'ı', 'I', 'İ', 'i', 'î', 'Î' -> b.append('i');
                case 'ö', 'Ö' -> b.append('o');
                case 'ş', 'Ş' -> b.append('s');
                case 'ü', 'Ü', 'û', 'Û' -> b.append(c == 'ü' || c == 'Ü' ? 'u' : 'u');
                case 'â', 'Â' -> b.append('a');
                case 'ê', 'Ê' -> b.append('e');
                default -> b.append(Character.toLowerCase(c));
            }
        }
        String r = b.toString().replaceAll("[^a-z0-9\\u0080-\\uffff]+", "-");
        return r.replaceAll("^-+|-+$", "");
    }

    // ------------------------------------------------------------------ official list

    private Map<String, Set<String>> readOfficial(Path file) throws Exception {
        if (!Files.exists(file)) {
            return null;
        }
        Map<String, Set<String>> map = new TreeMap<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] p = line.split("\t");
            if (p.length != 2) {
                throw new IllegalStateException("bad official line: " + line);
            }
            if (!map.computeIfAbsent(p[0].trim(), k -> new TreeSet<>()).add(p[1].trim())) {
                throw new IllegalStateException("duplicate official line: " + line);
            }
        }
        int total = map.values().stream().mapToInt(Set::size).sum();
        if (map.size() != 81 || total != 973) {
            throw new IllegalStateException("official list has " + map.size() + " provinces / " + total + " districts");
        }
        return map;
    }

    // ------------------------------------------------------------------ SQL

    private record Neighborhood(String name, String slug) {
    }

    private static final class DistrictRow {
        final String name;
        final String slug;
        final List<Neighborhood> neighborhoods = new ArrayList<>();
        int id;

        DistrictRow(String name, String slug) {
            this.name = name;
            this.slug = slug;
        }
    }

    private static final class CityRow {
        final int plate;
        final String name;
        final String slug;
        final List<DistrictRow> districts = new ArrayList<>();

        CityRow(int plate, String name, String slug) {
            this.plate = plate;
            this.name = name;
            this.slug = slug;
        }
    }

    private static String q(String s) {
        return "'" + s.replace("'", "''") + "'";
    }

    private String buildSql(List<CityRow> cities) {
        StringBuilder sb = new StringBuilder(2_000_000);
        sb.append("""
            -- V2: geography. neighborhood table, optional neighbourhood FKs, plate codes, and the seed data
            -- (81 provinces, 973 districts, mahalle; no villages).
            --
            -- GENERATED FILE. Do not edit by hand: rebuild it with tools/geo-seed/GeoSeed.java (see the README there).
            -- Source: ferhat-mousavi/turkiye-il-ilce-mahalle-koy (MIT), derived from
            -- melihkorkmaz/il-ilce-mahalle-geolocation-rest-api (MIT). Attribution: NOTICE in the repo root. Spec: docs/12-data-model.md, section 4.

            -- ---------------------------------------------------------------------------
            -- Schema
            -- ---------------------------------------------------------------------------

            alter table city add column plate_code smallint;

            create table neighborhood (
                id          integer generated by default as identity,
                district_id integer      not null,
                name        varchar(150) not null,
                slug        varchar(150) not null,
                constraint pk_neighborhood primary key (id),
                constraint fk_neighborhood_district foreign key (district_id) references district (id) on delete cascade,
                constraint uq_neighborhood_district_slug unique (district_id, slug)
            );
            create index ix_neighborhood_district on neighborhood (district_id);
            create index ix_neighborhood_name_trgm on neighborhood using gin (name public.gin_trgm_ops);

            alter table location add column neighborhood_id integer;
            alter table location add constraint fk_location_neighborhood
                foreign key (neighborhood_id) references neighborhood (id) on delete set null;
            create index ix_location_neighborhood on location (neighborhood_id);

            alter table account add column home_neighborhood_id integer;
            alter table account add constraint fk_account_home_neighborhood
                foreign key (home_neighborhood_id) references neighborhood (id) on delete set null;
            create index ix_account_home_neighborhood on account (home_neighborhood_id);

            -- ---------------------------------------------------------------------------
            -- Data. Explicit ids: city id = plate code; districts and neighbourhoods are numbered in sorted order.
            -- ---------------------------------------------------------------------------

            """);

        sb.append("insert into city (id, plate_code, name, slug) values\n");
        for (int i = 0; i < cities.size(); i++) {
            CityRow c = cities.get(i);
            sb.append("    (").append(c.plate).append(", ").append(c.plate).append(", ").append(q(c.name)).append(", ").append(q(c.slug)).append(')')
                .append(i < cities.size() - 1 ? ",\n" : ";\n");
        }
        sb.append('\n');

        int districtId = 0;
        List<String> districtRows = new ArrayList<>();
        for (CityRow c : cities) {
            for (DistrictRow d : c.districts) {
                d.id = ++districtId;
                districtRows.add("    (" + d.id + ", " + c.plate + ", " + q(d.name) + ", " + q(d.slug) + ")");
            }
        }
        appendBatches(sb, "insert into district (id, city_id, name, slug) values\n", districtRows, DISTRICT_BATCH);

        List<String> hoodRows = new ArrayList<>();
        int hoodId = 0;
        for (CityRow c : cities) {
            for (DistrictRow d : c.districts) {
                for (Neighborhood n : d.neighborhoods) {
                    hoodRows.add("    (" + (++hoodId) + ", " + d.id + ", " + q(n.name) + ", " + q(n.slug) + ")");
                }
            }
        }
        appendBatches(sb, "insert into neighborhood (id, district_id, name, slug) values\n", hoodRows, NEIGHBORHOOD_BATCH);

        sb.append("""
            -- ---------------------------------------------------------------------------
            -- Constraints on the filled column, and identity sequences (ids were given explicitly)
            -- ---------------------------------------------------------------------------

            alter table city alter column plate_code set not null;
            alter table city add constraint uq_city_plate_code unique (plate_code);
            alter table city add constraint ck_city_plate_code check (plate_code between 1 and 81);

            select setval(pg_get_serial_sequence('city', 'id'), (select max(id) from city));
            select setval(pg_get_serial_sequence('district', 'id'), (select max(id) from district));
            select setval(pg_get_serial_sequence('neighborhood', 'id'), (select max(id) from neighborhood));
            """);
        return sb.toString();
    }

    private static void appendBatches(StringBuilder sb, String head, List<String> rows, int batch) {
        for (int i = 0; i < rows.size(); i += batch) {
            int end = Math.min(rows.size(), i + batch);
            sb.append(head);
            for (int j = i; j < end; j++) {
                sb.append(rows.get(j)).append(j < end - 1 ? ",\n" : ";\n");
            }
            sb.append('\n');
        }
    }

    // ------------------------------------------------------------------ minimal JSON parser

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asObject(Object o) {
        if (o instanceof Map<?, ?> m) {
            return (Map<String, Object>) m;
        }
        throw new IllegalStateException("JSON object expected");
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asArray(Object o) {
        if (o instanceof List<?> l) {
            return (List<Object>) l;
        }
        throw new IllegalStateException("JSON array expected");
    }

    /** Parses objects, arrays and strings only (all this input contains). Anything else is an error. Keeps key order. */
    private static final class Json {
        private final String s;
        private int pos;

        Json(String s) {
            this.s = s.startsWith("﻿") ? s.substring(1) : s;
        }

        Object parseDocument() {
            Object v = value();
            skipWs();
            if (pos != s.length()) {
                throw error("trailing content");
            }
            return v;
        }

        private Object value() {
            skipWs();
            if (pos >= s.length()) {
                throw error("unexpected end");
            }
            char c = s.charAt(pos);
            return switch (c) {
                case '{' -> object();
                case '[' -> array();
                case '"' -> string();
                default -> throw error("unsupported value starting with '" + c + "'");
            };
        }

        private Map<String, Object> object() {
            Map<String, Object> m = new LinkedHashMap<>();
            pos++;
            skipWs();
            if (peek() == '}') {
                pos++;
                return m;
            }
            while (true) {
                skipWs();
                if (peek() != '"') {
                    throw error("object key expected");
                }
                String key = string();
                skipWs();
                expect(':');
                Object v = value();
                if (m.put(key, v) != null) {
                    throw error("duplicate key " + key);
                }
                skipWs();
                char c = next();
                if (c == '}') {
                    return m;
                }
                if (c != ',') {
                    throw error("',' or '}' expected");
                }
            }
        }

        private List<Object> array() {
            List<Object> l = new ArrayList<>();
            pos++;
            skipWs();
            if (peek() == ']') {
                pos++;
                return l;
            }
            while (true) {
                l.add(value());
                skipWs();
                char c = next();
                if (c == ']') {
                    return l;
                }
                if (c != ',') {
                    throw error("',' or ']' expected");
                }
            }
        }

        private String string() {
            expect('"');
            StringBuilder b = new StringBuilder();
            while (true) {
                if (pos >= s.length()) {
                    throw error("unterminated string");
                }
                char c = s.charAt(pos++);
                if (c == '"') {
                    return b.toString();
                }
                if (c == '\\') {
                    char e = next();
                    switch (e) {
                        case '"', '\\', '/' -> b.append(e);
                        case 'b' -> b.append('\b');
                        case 'f' -> b.append('\f');
                        case 'n' -> b.append('\n');
                        case 'r' -> b.append('\r');
                        case 't' -> b.append('\t');
                        case 'u' -> {
                            if (pos + 4 > s.length()) {
                                throw error("bad \\u escape");
                            }
                            b.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                            pos += 4;
                        }
                        default -> throw error("bad escape \\" + e);
                    }
                } else if (c < 0x20) {
                    throw error("control character in string");
                } else {
                    b.append(c);
                }
            }
        }

        private void skipWs() {
            while (pos < s.length() && (s.charAt(pos) == ' ' || s.charAt(pos) == '\n' || s.charAt(pos) == '\r' || s.charAt(pos) == '\t')) {
                pos++;
            }
        }

        private char peek() {
            if (pos >= s.length()) {
                throw error("unexpected end");
            }
            return s.charAt(pos);
        }

        private char next() {
            char c = peek();
            pos++;
            return c;
        }

        private void expect(char c) {
            if (next() != c) {
                throw error("'" + c + "' expected");
            }
        }

        private IllegalStateException error(String msg) {
            return new IllegalStateException("JSON error at offset " + pos + ": " + msg);
        }
    }
}
