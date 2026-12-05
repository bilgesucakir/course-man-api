package com.kursbul.api.search.service;

import com.kursbul.api.common.error.ApiException;
import com.kursbul.api.common.text.Text;
import com.kursbul.api.common.web.PageResponse;
import com.kursbul.api.search.dto.CourseCardResponse;
import com.kursbul.api.search.dto.CourseSearchRequest;
import com.kursbul.api.search.dto.SearchSort;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The public course search (doc 04, doc 18). Turns the validated query string into one parameterised SQL where-clause
 * (the filters live in {@link CourseFilters}, shared with the map): conditions are fixed text, every value is a bound
 * parameter ({@code :p0}, {@code :p1} ...). The visibility rules (published course, active provider) are added by
 * {@link CourseCardQueries} and cannot be switched off from here.
 */
@Service
public class CourseSearchService {

    static final int DEFAULT_SIZE = 20;

    private final CourseCardQueries queries;

    public CourseSearchService(CourseCardQueries queries) {
        this.queries = queries;
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseCardResponse> search(CourseSearchRequest r) {
        List<String> tokens = tokens(r.q());
        boolean hasText = !tokens.isEmpty();
        boolean hasOrigin = CourseFilters.checkLocation(r);
        SearchSort sort = chooseSort(r, hasOrigin, hasText);
        int page = r.page() == null ? 0 : r.page();
        int size = r.size() == null ? DEFAULT_SIZE : r.size();
        CourseFilters.checkRanges(r);

        SqlWhere w = new SqlWhere();
        String phrase = CourseFilters.apply(w, r, hasOrigin, tokens);

        if (hasOrigin) {
            w.params().addValue("lat", r.lat().doubleValue());
            w.params().addValue("lng", r.lng().doubleValue());
        }
        String extraWhere = w.sql();
        String score = "0";
        MapSqlParameterSource countParams = copy(w.params());
        if (sort == SearchSort.RELEVANCE) {
            score = relevanceScore(w, phrase);
        }
        String orderBy = switch (sort) {
            case DISTANCE -> "dist asc nulls last, c.published_at desc, c.id";
            case PRICE -> "monthly asc nulls last, c.published_at desc, c.id";
            case NEWEST -> "c.published_at desc, c.id";
            case RELEVANCE -> "score desc, c.published_at desc, c.id";
        };
        List<CourseCardResponse> items = queries.fetch(extraWhere, score, hasOrigin, orderBy, w.params(), size, (long) page * size);
        long total = queries.count(extraWhere, countParams);
        int totalPages = (int) ((total + size - 1) / size);
        return new PageResponse<>(items, page, size, total, totalPages);
    }

    private static SearchSort chooseSort(CourseSearchRequest r, boolean hasOrigin, boolean hasText) {
        SearchSort sort = r.sort() != null ? r.sort() : hasOrigin ? SearchSort.DISTANCE : SearchSort.NEWEST;
        if (sort == SearchSort.DISTANCE && !hasOrigin) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SORT_NEEDS_LOCATION", "Sorting by distance needs lat and lng.");
        }
        if (sort == SearchSort.RELEVANCE && !hasText) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SORT_NEEDS_QUERY", "Sorting by relevance needs a text query (q).");
        }
        return sort;
    }

    /** The folded words of the text query (at most 6); empty when blank. Over 100 characters (after trimming) is a 400. */
    static List<String> tokens(String q) {
        return CourseFilters.tokens(q);
    }

    /**
     * Relevance of the whole phrase: course name starts with it (4), contains it (3), a branch / sub-branch / alias
     * contains it (2), the provider name contains it (1). Ties: newest first.
     */
    private String relevanceScore(SqlWhere w, String phrase) {
        String prefix = w.bind(Text.escapeLike(phrase) + "%");
        String contains = w.bind("%" + Text.escapeLike(phrase) + "%");
        return "(case when fold_tr(c.name) like " + prefix + " escape '\\' then 4 when fold_tr(c.name) like " + contains + " escape '\\' then 3 else 0 end"
                + " + case when fold_tr(b.name_tr) like " + contains + " escape '\\' or " + CourseFilters.subBranchOrAliasMatch(contains) + " then 2 else 0 end"
                + " + case when fold_tr(p.name) like " + contains + " escape '\\' then 1 else 0 end)";
    }

    private static MapSqlParameterSource copy(MapSqlParameterSource source) {
        MapSqlParameterSource c = new MapSqlParameterSource();
        c.addValues(source.getValues());
        return c;
    }

}
