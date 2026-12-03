package com.kursbul.api.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.kursbul.api.support.SearchTestBase;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** The public search routes are limited per IP (doc 18). Own context with low limits; the other tests use very high ones. */
@TestPropertySource(properties = {
        "kursbul.rate-limit.search-per-ip=3",
        "kursbul.rate-limit.public-read-per-ip=2"})
class SearchRateLimitTest extends SearchTestBase {

    @Test
    void searchIsLimitedPerIpAndAnswers429WithRetryAfter() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(status("/api/v1/courses/search?q=" + newTag())).isEqualTo(200);
        }
        var r = publicGet("/api/v1/courses/search?q=" + newTag());
        assertThat(r.getResponse().getStatus()).isEqualTo(429);
        assertThat(read(r.getResponse().getContentAsString(), "$.code")).isEqualTo("TOO_MANY_REQUESTS");
        assertThat(r.getResponse().getHeader("Retry-After")).isNotBlank();
        // Provider search shares the search budget.
        assertThat(status("/api/v1/providers/search?q=x")).isEqualTo(429);
    }

    @Test
    void publicPagesHaveTheirOwnLimit() throws Exception {
        for (int i = 0; i < 2; i++) {
            assertThat(status("/api/v1/courses/" + UUID.randomUUID() + "/public")).isEqualTo(404);
        }
        assertThat(status("/api/v1/courses/" + UUID.randomUUID() + "/public")).isEqualTo(429);
        assertThat(status("/api/v1/providers/" + UUID.randomUUID() + "/public")).isEqualTo(429);
    }
}
