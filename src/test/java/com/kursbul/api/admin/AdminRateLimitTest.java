package com.kursbul.api.admin;

import static org.assertj.core.api.Assertions.assertThat;

import com.kursbul.api.support.AdminTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

/** Admin routes are limited per admin account (doc 23). Own context with a low limit; other accounts are not affected. */
@TestPropertySource(properties = "kursbul.rate-limit.admin-per-account-per-minute=4")
class AdminRateLimitTest extends AdminTestBase {

    @Test
    void anAdminIsLimitedPerAccountAndOthersKeepTheirOwnBudget() throws Exception {
        Login first = admin();
        Login second = admin();
        Login user = plainUser();
        for (int i = 0; i < 4; i++) {
            ok("GET", first, "/api/v1/admin/reports", null, 200);
        }
        MvcResult limited = call("GET", first, "/api/v1/admin/activity", null);
        assertThat(limited.getResponse().getStatus()).isEqualTo(429);
        assertThat(read(limited.getResponse().getContentAsString(), "$.code")).isEqualTo("TOO_MANY_REQUESTS");
        assertThat(limited.getResponse().getHeader("Retry-After")).isNotBlank();
        // Another admin has a budget of their own, and a user's refused calls do not use up anybody's.
        ok("GET", second, "/api/v1/admin/reports", null, 200);
        for (int i = 0; i < 6; i++) {
            ok("GET", user, "/api/v1/admin/reports", null, 403);
        }
        ok("GET", second, "/api/v1/admin/reports", null, 200);
        // The rest of the API is not limited by this bucket.
        ok("GET", first, "/api/v1/accounts/" + first.accountId(), null, 200);
    }
}
