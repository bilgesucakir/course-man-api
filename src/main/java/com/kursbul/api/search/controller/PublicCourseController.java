package com.kursbul.api.search.controller;

import com.kursbul.api.common.web.ClientIp;
import com.kursbul.api.common.web.PageResponse;
import com.kursbul.api.config.RateLimitProperties;
import com.kursbul.api.search.dto.CourseCardResponse;
import com.kursbul.api.search.dto.CourseSearchRequest;
import com.kursbul.api.search.dto.PublicCourseResponse;
import com.kursbul.api.search.service.CourseSearchService;
import com.kursbul.api.search.service.PublicCourseService;
import com.kursbul.api.security.ratelimit.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public course search and course page (doc 18). No token needed (and a token is ignored); read only. Both routes are
 * on the public list in {@code SecurityConfig}. Rate limited per IP.
 */
@Tag(name = "Search", description = "Public course search and course pages (no login needed)")
@RestController
@RequestMapping(path = "/api/v1/courses", produces = MediaType.APPLICATION_JSON_VALUE)
public class PublicCourseController {

    private final CourseSearchService search;
    private final PublicCourseService courses;
    private final RateLimiter limiter;
    private final RateLimitProperties limits;

    public PublicCourseController(CourseSearchService search, PublicCourseService courses, RateLimiter limiter, RateLimitProperties limits) {
        this.search = search;
        this.courses = courses;
        this.limiter = limiter;
        this.limits = limits;
    }

    @Operation(summary = "Search published courses: filters, near me or chosen place, text, sort, paging (public)")
    @GetMapping("/search")
    public PageResponse<CourseCardResponse> search(@Valid CourseSearchRequest request, HttpServletRequest http) {
        limiter.check("search-ip", ClientIp.of(http), limits.searchPerIp(), limits.publicReadWindow());
        return search.search(request);
    }

    @Operation(summary = "The public page of a published course (404 COURSE_NOT_FOUND for anything not public)")
    @GetMapping("/{courseId}/public")
    public PublicCourseResponse get(@PathVariable UUID courseId, HttpServletRequest http) {
        limiter.check("public-read-ip", ClientIp.of(http), limits.publicReadPerIp(), limits.publicReadWindow());
        return courses.get(courseId);
    }
}
