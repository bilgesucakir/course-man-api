package com.kursbul.api.account;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kursbul.api.support.AuthTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** The email change shares the resend and the code-attempt limits of the other code flows (the test profile lifts them, so small ones are set here). */
@TestPropertySource(properties = {"kursbul.rate-limit.resend-per-account=3", "kursbul.rate-limit.code-attempt-per-account=100"})
class EmailChangeRateLimitTest extends AuthTestBase {

    @Test
    void requestsAreLimitedPerAccountAndWrongPasswordsCount() throws Exception {
        String body = registerVerifyAndLogin(uniqueEmail());
        String url = "/api/v1/accounts/" + read(body, "$.accountId") + "/email-change";
        String token = read(body, "$.accessToken");
        for (int i = 0; i < 3; i++) {
            mvc.perform(authed(postJson(url, json("newEmail", uniqueEmail(), "currentPassword", "WrongPassword123")), token)).andExpect(status().isForbidden());
        }
        mvc.perform(authed(postJson(url, json("newEmail", uniqueEmail(), "currentPassword", PASSWORD)), token))
                .andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
    }
}
