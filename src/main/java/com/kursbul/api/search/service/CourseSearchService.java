package com.kursbul.api.search.service;

import com.kursbul.api.common.error.ApiException;
import com.kursbul.api.common.text.Text;
import com.kursbul.api.common.web.PageResponse;
import com.kursbul.api.entity.course.enums.CourseGender;
import com.kursbul.api.search.dto.CourseCardResponse;
import com.kursbul.api.search.dto.CourseSearchRequest;
import com.kursbul.api.search.dto.SearchSort;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The public course search (doc 04, doc 18). Turns the validated query string into one parameterised SQL where-clause:
 * conditions are fixed text, every value is a bound parameter ({@code :p0}, {@code :p1} ...). The visibility rules
 * (published course, active provider) are added by {@link CourseCardQueries} and cannot be switched off from here.
 */
@Service
public class CourseSearchService {

    static final int DEFAULT_SIZE = 20;
    static final int DEFAULT_RADIUS_KM = 10;
    static final int MAX_TEXT_LENGTH = 100;
    private static final int MAX_TOKENS = 6;

    private final CourseCardQueries queries;

    public CourseSearchService(CourseCardQueries queries) {
        this.queries = queries;
    }

    /** Collects conditions and bound values while a query is built. */
    private static final class Where {
        private final List<String> conditions = new ArrayList<>();
        private final MapSqlParameterSource params = new MapSqlParameterSource();
        private int counter;

        /** Binds a value and returns its placeholder, e.g. ":p3". */
        String bind(Object value) {
            String name = "p" + counter++;
            params.addValue(name, value);
            return ":" + name;
        }

        void add(String condition) {
            conditions.add(condition);
        }

        String sql() {
            return conditions.isEmpty() ? "" : " and " + String.join(" and ", conditions);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseCardResponse> search(CourseSearchRequest r) {
        List<String> tokens = tokens(r.q());
        boolean hasText = !tokens.isEmpty();
        boolean hasOrigin = checkLocation(r);
        SearchSort sort = chooseSort(r, hasOrigin, hasText);
        int page = r.page() == null ? 0 : r.page();
        int size = r.size() == null ? DEFAULT_SIZE : r.size();
        checkRanges(r);

        Where w = new Where();
        addCatalogFilters(w, r);
        addPeopleFilters(w, r);
        addScheduleFilters(w, r);
        addPriceAndPeriodFilters(w, r);
        addFlagFilters(w, r);
        addPlaceFilters(w, r, hasOrigin);
        String phrase = hasText ? addTextFilter(w, tokens) : null;

        if (hasOrigin) {
            w.params.addValue("lat", r.lat().doubleValue());
            w.params.addValue("lng", r.lng().doubleValue());
        }
        String extraWhere = w.sql();
        String score = "0";
        MapSqlParameterSource countParams = copy(w.params);
        if (sort == SearchSort.RELEVANCE) {
            score = relevanceScore(w, phrase);
        }
        String orderBy = switch (sort) {
            case DISTANCE -> "dist asc nulls last, c.published_at desc, c.id";
            case PRICE -> "monthly asc nulls last, c.published_at desc, c.id";
            case NEWEST -> "c.published_at desc, c.id";
            case RELEVANCE -> "score desc, c.published_at desc, c.id";
        };
        List<CourseCardResponse> items = queries.fetch(extraWhere, score, hasOrigin, orderBy, w.params, size, (long) page * size);
        long total = queries.count(extraWhere, countParams);
        int totalPages = (int) ((total + size - 1) / size);
        return new PageResponse<>(items, page, size, total, totalPages);
    }

    // ---------------------------------------------------------------- validation

    private static boolean checkLocation(CourseSearchRequest r) {
        if ((r.lat() == null) != (r.lng() == null)) {
            throw bad("LOCATION_INCOMPLETE", "Send both lat and lng, or neither.");
        }
        return r.lat() != null;
    }

    private static SearchSort chooseSort(CourseSearchRequest r, boolean hasOrigin, boolean hasText) {
        SearchSort sort = r.sort() != null ? r.sort() : hasOrigin ? SearchSort.DISTANCE : SearchSort.NEWEST;
        if (sort == SearchSort.DISTANCE && !hasOrigin) {
            throw bad("SORT_NEEDS_LOCATION", "Sorting by distance needs lat and lng.");
        }
        if (sort == SearchSort.RELEVANCE && !hasText) {
            throw bad("SORT_NEEDS_QUERY", "Sorting by relevance needs a text query (q).");
        }
        return sort;
    }

    private static void checkRanges(CourseSearchRequest r) {
        if (greater(r.minPrice(), r.maxPrice()) || greater(r.minHoursPerWeek(), r.maxHoursPerWeek())
                || (r.minSessionsPerWeek() != null && r.maxSessionsPerWeek() != null && r.minSessionsPerWeek() > r.maxSessionsPerWeek())
                || (r.dateFrom() != null && r.dateTo() != null && r.dateTo().isBefore(r.dateFrom()))) {
            throw bad("INVALID_RANGE", "A maximum or end value is smaller than its minimum or start value.");
        }
    }

    private static boolean greater(BigDecimal min, BigDecimal max) {
        return min != null && max != null && min.compareTo(max) > 0;
    }

    private static ApiException bad(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    /** The folded words of the text query (at most 6); empty when blank. Over 100 characters (after trimming) is a 400. */
    static List<String> tokens(String q) {
        String t = Text.normalizeName(q);
        if (t == null || t.isEmpty()) {
            return List.of();
        }
        if (t.length() > MAX_TEXT_LENGTH) {
            throw bad("VALIDATION_FAILED", "The request is not valid. Check the fields and try again.");
        }
        Set<String> words = new LinkedHashSet<>();
        for (String word : Text.fold(t).split(" ")) {
            if (!word.isEmpty()) {
                words.add(word);
            }
        }
        return words.stream().limit(MAX_TOKENS).toList();
    }

    // ---------------------------------------------------------------- filters

    private static List<String> names(List<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).toList();
    }

    private static boolean has(List<?> list) {
        return list != null && !list.isEmpty();
    }

    private static boolean on(Boolean flag) {
        return Boolean.TRUE.equals(flag);
    }

    private void addCatalogFilters(Where w, CourseSearchRequest r) {
        if (has(r.types())) {
            w.add("c.type in (" + w.bind(names(r.types())) + ")");
        }
        if (has(r.categoryIds())) {
            w.add("b.category_id in (" + w.bind(r.categoryIds()) + ")");
        }
        if (has(r.branchIds())) {
            w.add("c.branch_id in (" + w.bind(r.branchIds()) + ")");
        }
        if (has(r.subBranchIds())) {
            w.add("exists (select 1 from course_sub_branch csb where csb.course_id = c.id and csb.sub_branch_id in ("
                    + w.bind(r.subBranchIds()) + "))");
        }
        if (r.lessonFormat() != null) {
            w.add("c.lesson_format = " + w.bind(r.lessonFormat().name()));
        }
        if (has(r.providerTypes())) {
            w.add("p.provider_type in (" + w.bind(names(r.providerTypes())) + ")");
        }
    }

    private void addPeopleFilters(Where w, CourseSearchRequest r) {
        // Age OR grade: age fits the courses with an age range, grade fits Egitim. With both, either may match.
        List<String> fits = new ArrayList<>();
        if (r.age() != null) {
            String age = w.bind(r.age());
            fits.add("(c.type <> 'EDUCATION' and c.age_min <= " + age + " and (c.age_max is null or c.age_max >= " + age + "))");
        }
        if (r.grade() != null) {
            String grade = w.bind(r.grade());
            fits.add("(c.type = 'EDUCATION' and (c.all_grade_levels or (c.grade_min <= " + grade + " and c.grade_max >= " + grade + ")))");
        }
        if (!fits.isEmpty()) {
            w.add("(" + String.join(" or ", fits) + ")");
        }
        // Gender is a sports rule: "male" also shows all-gender courses; the other types are not filtered by it.
        if (r.gender() == CourseGender.MALE || r.gender() == CourseGender.FEMALE) {
            w.add("(c.type <> 'SPORTS' or c.gender in ('ALL', " + w.bind(r.gender().name()) + "))");
        }
        if (r.tryoutRequired() != null) {
            w.add("(c.type = 'SPORTS' and c.tryout_required = " + w.bind(r.tryoutRequired()) + ")");
        }
        if (on(r.para())) {
            w.add("(c.type = 'SPORTS' and c.is_para)");
        }
    }

    private void addScheduleFilters(Where w, CourseSearchRequest r) {
        if (has(r.days()) || r.startAfter() != null || r.endBefore() != null) {
            StringBuilder s = new StringBuilder("exists (select 1 from course_schedule_slot s where s.course_id = c.id");
            if (has(r.days())) {
                s.append(" and s.day_of_week in (").append(w.bind(r.days())).append(")");
            }
            if (r.startAfter() != null) {
                s.append(" and s.start_time >= ").append(w.bind(r.startAfter()));
            }
            if (r.endBefore() != null) {
                s.append(" and s.end_time <= ").append(w.bind(r.endBefore()));
            }
            w.add(s.append(")").toString());
        }
        if (r.minSessionsPerWeek() != null) {
            w.add("sch.sessions >= " + w.bind(r.minSessionsPerWeek()));
        }
        if (r.maxSessionsPerWeek() != null) {
            w.add("sch.sessions <= " + w.bind(r.maxSessionsPerWeek()));
        }
        if (r.minHoursPerWeek() != null) {
            w.add("sch.hours >= " + w.bind(r.minHoursPerWeek()));
        }
        if (r.maxHoursPerWeek() != null) {
            w.add("sch.hours <= " + w.bind(r.maxHoursPerWeek()));
        }
    }

    private void addPriceAndPeriodFilters(Where w, CourseSearchRequest r) {
        if (r.free() != null) {
            w.add(r.free() ? "c.is_free" : "not c.is_free");
        }
        // A course without a comparable monthly price (null) never matches a price bound.
        if (r.minPrice() != null) {
            w.add("(" + CourseCardQueries.MONTHLY_PRICE + ") >= " + w.bind(r.minPrice()));
        }
        if (r.maxPrice() != null) {
            w.add("(" + CourseCardQueries.MONTHLY_PRICE + ") <= " + w.bind(r.maxPrice()));
        }
        if (has(r.periodTypes())) {
            w.add("c.period_type in (" + w.bind(names(r.periodTypes())) + ")");
        }
        if (r.dateFrom() != null || r.dateTo() != null) {
            // All-year courses run in every period; the others when their dates overlap the asked dates.
            StringBuilder s = new StringBuilder("(c.period_type = 'ALL_YEAR' or (");
            List<String> parts = new ArrayList<>();
            if (r.dateTo() != null) {
                parts.add("c.start_date <= " + w.bind(r.dateTo()));
            }
            if (r.dateFrom() != null) {
                parts.add("c.end_date >= " + w.bind(r.dateFrom()));
            }
            w.add(s.append(String.join(" and ", parts)).append("))").toString());
        }
    }

    private void addFlagFilters(Where w, CourseSearchRequest r) {
        if (on(r.freeTrial())) {
            w.add("c.free_trial");
        }
        if (on(r.acceptingApplications())) {
            w.add("c.accepting_applications");
        }
        if (on(r.openToDisabilities())) {
            w.add("c.disability_approach <> 'STANDARD'");
        }
        if (has(r.disabilityTypes())) {
            w.add("exists (select 1 from course_disability_type cdt where cdt.course_id = c.id and cdt.disability_type in ("
                    + w.bind(names(r.disabilityTypes())) + "))");
        }
        if (r.disabilityApproach() != null) {
            w.add("c.disability_approach = " + w.bind(r.disabilityApproach().name()));
        }
        if (on(r.wheelchairAccessible())) {
            w.add("exists (select 1 from location_accessibility la where la.location_id = c.location_id "
                    + "and la.feature = 'STEP_FREE_ACCESS' and la.available)");
        }
        if (has(r.accessibilityFeatures())) {
            // Every chosen feature is needed (AND): someone who ticks "lift" and "toilet" needs both.
            for (String feature : new LinkedHashSet<>(names(r.accessibilityFeatures()))) {
                w.add("exists (select 1 from location_accessibility la where la.location_id = c.location_id and la.feature = "
                        + w.bind(feature) + " and la.available)");
            }
        }
        if (r.equipment() != null) {
            switch (r.equipment()) {
                case NONE_NEEDED -> w.add("not c.equipment_needed");
                case PROVIDED -> w.add("(c.equipment_needed and coalesce(c.equipment_provided, false))");
                case RENTAL -> w.add("coalesce(c.equipment_rent, false)");
            }
        }
        if (on(r.noExtraFees())) {
            w.add("not c.has_other_fees");
        }
    }

    /**
     * Location (doc 04). {@code online=true} alone means "only online courses" and replaces every place condition.
     * Otherwise, with a place condition, a course matches by its venue (near me: within the radius; chosen place:
     * district / city / neighbourhood), or, for "at the client's home" and "outdoors" courses of a provider that
     * lists service areas, by those districts (chosen place only). Online and "to be agreed" courses are left out
     * unless {@code includeOnline=true}.
     */
    private void addPlaceFilters(Where w, CourseSearchRequest r, boolean hasOrigin) {
        if (on(r.online())) {
            w.add("c.location_mode = 'ONLINE'");
            return;
        }
        boolean chosenPlace = r.cityId() != null || r.districtId() != null || r.neighborhoodId() != null;
        if (!hasOrigin && !chosenPlace) {
            return;
        }
        List<String> venue = new ArrayList<>();
        venue.add("c.location_mode = 'VENUE'");
        if (hasOrigin) {
            double radiusKm = r.radiusKm() == null ? DEFAULT_RADIUS_KM : r.radiusKm().doubleValue();
            venue.add("ST_DWithin(l.geo, " + CourseCardQueries.originPoint() + ", " + w.bind(radiusKm * 1000) + ")");
        }
        if (r.neighborhoodId() != null) {
            venue.add("l.neighborhood_id = " + w.bind(r.neighborhoodId()));
        }
        if (r.districtId() != null) {
            venue.add("l.district_id = " + w.bind(r.districtId()));
        }
        if (r.cityId() != null) {
            venue.add("d.city_id = " + w.bind(r.cityId()));
        }
        List<String> options = new ArrayList<>();
        options.add("(" + String.join(" and ", venue) + ")");
        if (!hasOrigin && r.neighborhoodId() == null) {
            StringBuilder area = new StringBuilder("(c.location_mode in ('CLIENT_HOME', 'OUTDOORS') and exists (select 1 from "
                    + "provider_service_area sa join district sd on sd.id = sa.district_id where sa.provider_id = c.provider_id");
            if (r.districtId() != null) {
                area.append(" and sa.district_id = ").append(w.bind(r.districtId()));
            }
            if (r.cityId() != null) {
                area.append(" and sd.city_id = ").append(w.bind(r.cityId()));
            }
            options.add(area.append("))").toString());
        }
        if (on(r.includeOnline())) {
            options.add("c.location_mode in ('ONLINE', 'TO_BE_AGREED')");
        }
        w.add("(" + String.join(" or ", options) + ")");
    }

    /** Every word must match the course name, its custom branch name, the provider name, a branch, sub-branch or alias. */
    private String addTextFilter(Where w, List<String> tokens) {
        for (String token : tokens) {
            String like = w.bind("%" + Text.escapeLike(token) + "%");
            w.add("(" + matchAnywhere(like) + ")");
        }
        return String.join(" ", tokens);
    }

    private static String matchAnywhere(String like) {
        return "fold_tr(c.name) like " + like + " escape '\\' "
                + "or fold_tr(c.custom_branch_name) like " + like + " escape '\\' "
                + "or fold_tr(p.name) like " + like + " escape '\\' "
                + "or fold_tr(b.name_tr) like " + like + " escape '\\' "
                + "or fold_tr(b.name_en) like " + like + " escape '\\' "
                + "or " + subBranchOrAliasMatch(like);
    }

    private static String subBranchOrAliasMatch(String like) {
        return "exists (select 1 from course_sub_branch csb join sub_branch sb on sb.id = csb.sub_branch_id "
                + "where csb.course_id = c.id and (fold_tr(sb.name_tr) like " + like + " escape '\\' or fold_tr(sb.name_en) like " + like + " escape '\\')) "
                + "or exists (select 1 from branch_alias ba where ba.branch_id = c.branch_id and fold_tr(ba.alias) like " + like + " escape '\\' "
                + "and (ba.sub_branch_id is null or ba.sub_branch_id in (select csb2.sub_branch_id from course_sub_branch csb2 where csb2.course_id = c.id)))";
    }

    /**
     * Relevance of the whole phrase: course name starts with it (4), contains it (3), a branch / sub-branch / alias
     * contains it (2), the provider name contains it (1). Ties: newest first.
     */
    private String relevanceScore(Where w, String phrase) {
        String prefix = w.bind(Text.escapeLike(phrase) + "%");
        String contains = w.bind("%" + Text.escapeLike(phrase) + "%");
        return "(case when fold_tr(c.name) like " + prefix + " escape '\\' then 4 when fold_tr(c.name) like " + contains + " escape '\\' then 3 else 0 end"
                + " + case when fold_tr(b.name_tr) like " + contains + " escape '\\' or " + subBranchOrAliasMatch(contains) + " then 2 else 0 end"
                + " + case when fold_tr(p.name) like " + contains + " escape '\\' then 1 else 0 end)";
    }

    private static MapSqlParameterSource copy(MapSqlParameterSource source) {
        MapSqlParameterSource c = new MapSqlParameterSource();
        c.addValues(source.getValues());
        return c;
    }

}
